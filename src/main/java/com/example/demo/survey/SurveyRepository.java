package com.example.demo.survey;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Repository
public class SurveyRepository {

	private final JdbcClient jdbc;

	private final JsonMapper json;

	public SurveyRepository(JdbcClient jdbc, JsonMapper json) {
		this.jdbc = jdbc;
		this.json = json;
	}

	public Survey insert(String title, JsonNode questions) {
		return jdbc.sql("""
				INSERT INTO surveys (title, questions)
				VALUES (:title, CAST(:questions AS jsonb))
				RETURNING *
				""")
			.param("title", title)
			.param("questions", json.writeValueAsString(questions))
			.query(this::mapSurvey)
			.single();
	}

	public Optional<Survey> findById(long id) {
		return jdbc.sql("SELECT * FROM surveys WHERE id = :id")
			.param("id", id)
			.query(this::mapSurvey)
			.optional();
	}

	/** 樂觀鎖更新：只有版本仍是 expectedVersion 時才會覆蓋，否則回傳 empty。 */
	public Optional<Survey> update(long id, int expectedVersion, String title, JsonNode questions) {
		return jdbc.sql("""
				UPDATE surveys
				SET title = :title, questions = CAST(:questions AS jsonb),
				    version = version + 1, updated_at = now()
				WHERE id = :id AND version = :expectedVersion
				RETURNING *
				""")
			.param("title", title)
			.param("questions", json.writeValueAsString(questions))
			.param("id", id)
			.param("expectedVersion", expectedVersion)
			.query(this::mapSurvey)
			.optional();
	}

	public long insertResponse(long surveyId, int surveyVersion, JsonNode answers) {
		return jdbc.sql("""
				INSERT INTO responses (survey_id, survey_version, answers)
				VALUES (:surveyId, :surveyVersion, CAST(:answers AS jsonb))
				RETURNING id
				""")
			.param("surveyId", surveyId)
			.param("surveyVersion", surveyVersion)
			.param("answers", json.writeValueAsString(answers))
			.query(Long.class)
			.single();
	}

	private Survey mapSurvey(ResultSet rs, int rowNum) throws SQLException {
		return new Survey(rs.getLong("id"), rs.getString("title"), json.readTree(rs.getString("questions")),
				rs.getInt("version"), rs.getObject("updated_at", OffsetDateTime.class));
	}

}
