package com.example.demo.survey;

import java.util.HashSet;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.JsonNode;

@Service
public class SurveyService {

	private final SurveyRepository surveyRepository;

	public SurveyService(SurveyRepository surveys) {
		this.surveyRepository = surveys;
	}

	public Survey create(String title, JsonNode questions) {
		validateSurvey(title, questions);
		return surveyRepository.insert(title, questions);
	}

	public Survey get(long id) {
		return surveyRepository.findById(id)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "找不到問卷 " + id));
	}

	/** 發布新版，直接覆蓋舊題目（目前刻意不保留舊版）。 */
	public Survey publish(long id, Integer version, String title, JsonNode questions) {
		require(version != null, "version 為必填");
		validateSurvey(title, questions);
		return surveyRepository.update(id, version, title, questions).orElseThrow(() -> versionConflict(get(id)));
	}

	/**
	 * 目前刻意保留的競態：檢查版本與寫入答案之間沒有加鎖，新版若剛好在中間發布，舊版答案仍會寫入。
	 * 之後會先寫測試重現，再修正。
	 */
	public long submit(long id, Integer version, JsonNode answers) {
		require(version != null, "version 為必填");
		require(answers != null && answers.isObject(), "answers 必須是物件");
		Survey survey = get(id);
		if (survey.version() != version) {
			throw versionConflict(survey);
		}
		return surveyRepository.insertResponse(id, version, answers);
	}

	private static void validateSurvey(String title, JsonNode questions) {
		require(title != null && !title.isBlank(), "title 為必填");
		require(questions != null && questions.isArray() && !questions.isEmpty(), "questions 必須是非空陣列");
		Set<String> ids = new HashSet<>();
		for (JsonNode question : questions) {
			JsonNode id = question.get("id");
			require(id != null && id.isString() && !id.stringValue().isBlank(), "每題都必須有字串 id");
			require(ids.add(id.stringValue()), "題目 id 重複：" + id.stringValue());
		}
	}

	private static void require(boolean condition, String message) {
		if (!condition) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
		}
	}

	private static ResponseStatusException versionConflict(Survey current) {
		return new ResponseStatusException(HttpStatus.CONFLICT, "問卷已更新，目前版本為 " + current.version());
	}

}
