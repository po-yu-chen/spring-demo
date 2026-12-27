package com.example.demo.survey;

import java.time.OffsetDateTime;

import tools.jackson.databind.JsonNode;

public record Survey(long id, String title, JsonNode questions, int version, OffsetDateTime updatedAt) {
}
