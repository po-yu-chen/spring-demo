package com.example.demo.survey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;

/** 每個測試結束後會 rollback，不會在本機資料庫留下資料。 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SurveyApiTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	JsonMapper json;

	@Autowired
	JdbcClient jdbc;

	@Test
	void createsAndReadsSurvey() throws Exception {
		long id = createSurvey();
		mvc.perform(get("/surveys/{id}", id))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title").value("咖啡問卷"))
			.andExpect(jsonPath("$.version").value(1))
			.andExpect(jsonPath("$.questions[0].id").value("q1"));
	}

	@Test
	void publishOverwritesQuestionsAndIncrementsVersion() throws Exception {
		long id = createSurvey();
		publish(id, 1).andExpect(status().isOk()).andExpect(jsonPath("$.version").value(2));
		mvc.perform(get("/surveys/{id}", id))
			.andExpect(jsonPath("$.version").value(2))
			.andExpect(jsonPath("$.questions.length()").value(1))
			.andExpect(jsonPath("$.questions[0].id").value("q2"));
	}

	@Test
	void publishWithStaleVersionIsRejected() throws Exception {
		long id = createSurvey();
		publish(id, 1).andExpect(status().isOk());
		publish(id, 1).andExpect(status().isConflict());
		mvc.perform(get("/surveys/{id}", id)).andExpect(jsonPath("$.version").value(2));
	}

	@Test
	void submitStoresAnswersWithVersion() throws Exception {
		long id = createSurvey();
		submit(id, 1).andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNumber());
		assertThat(jdbc.sql("SELECT survey_version || ':' || (answers ->> 'q1') FROM responses WHERE survey_id = ?")
			.param(id)
			.query(String.class)
			.list()).containsExactly("1:是");
	}

	@Test
	void submitWithStaleVersionIsRejected() throws Exception {
		long id = createSurvey();
		publish(id, 1).andExpect(status().isOk());
		submit(id, 1).andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("問卷已更新，目前版本為 2"));
		assertThat(jdbc.sql("SELECT count(*) FROM responses WHERE survey_id = ?")
			.param(id)
			.query(Long.class)
			.single()).isZero();
	}

	@Test
	void unknownSurveyIsNotFound() throws Exception {
		mvc.perform(get("/surveys/{id}", -1)).andExpect(status().isNotFound());
		publish(-1, 1).andExpect(status().isNotFound());
		submit(-1, 1).andExpect(status().isNotFound());
	}

	@Test
	void invalidInputIsBadRequest() throws Exception {
		send(post("/surveys"), "{\"title\":\"x\"}").andExpect(status().isBadRequest());
		send(post("/surveys"), "{\"title\":\"x\",\"questions\":[{\"text\":\"沒有 id\"}]}")
			.andExpect(status().isBadRequest());
		send(post("/surveys"), "{\"title\":\"x\",\"questions\":[{\"id\":\"q1\"},{\"id\":\"q1\"}]}")
			.andExpect(status().isBadRequest());
		long id = createSurvey();
		send(post("/surveys/{id}/responses", id), "{\"answers\":{}}").andExpect(status().isBadRequest());
		send(post("/surveys/{id}/responses", id), "{\"version\":1,\"answers\":null}")
			.andExpect(status().isBadRequest());
	}

	private long createSurvey() throws Exception {
		String body = send(post("/surveys"), """
				{"title": "咖啡問卷", "questions": [{"id": "q1", "text": "你喜歡咖啡嗎？"}]}
				""").andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return json.readTree(body).get("id").longValue();
	}

	private ResultActions publish(long id, int version) throws Exception {
		return send(put("/surveys/{id}", id), """
				{"version": %d, "title": "咖啡問卷", "questions": [{"id": "q2", "text": "多久喝一次？"}]}
				""".formatted(version));
	}

	private ResultActions submit(long id, int version) throws Exception {
		return send(post("/surveys/{id}/responses", id), """
				{"version": %d, "answers": {"q1": "是"}}
				""".formatted(version));
	}

	private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
		return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
	}

}
