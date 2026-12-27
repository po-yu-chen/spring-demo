package com.example.demo.survey;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/surveys")
public class SurveyController {

	private final SurveyService service;

	public SurveyController(SurveyService service) {
		this.service = service;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public Survey create(@RequestBody CreateRequest request) {
		return service.create(request.title(), request.questions());
	}

	@GetMapping("/{id}")
	public Survey get(@PathVariable("id") long id) {
		return service.get(id);
	}

	@PutMapping("/{id}")
	public Survey publish(@PathVariable("id") long id, @RequestBody PublishRequest request) {
		return service.publish(id, request.version(), request.title(), request.questions());
	}

	@PostMapping("/{id}/responses")
	@ResponseStatus(HttpStatus.CREATED)
	public SubmitResult submit(@PathVariable("id") long id, @RequestBody SubmitRequest request) {
		return new SubmitResult(service.submit(id, request.version(), request.answers()));
	}

	public record CreateRequest(String title, JsonNode questions) {
	}

	/** version 是編輯時所依據的版本，不是新版號。 */
	public record PublishRequest(Integer version, String title, JsonNode questions) {
	}

	public record SubmitRequest(Integer version, JsonNode answers) {
	}

	public record SubmitResult(long id) {
	}

}
