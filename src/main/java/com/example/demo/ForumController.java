package com.example.demo;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/forums")
public class ForumController {

	private final ForumService forumService;

	public ForumController(ForumService forumService) {
		this.forumService = forumService;
	}

	@GetMapping
	public List<ForumTopic> list(
			@RequestParam(required = false) String title,
			@RequestParam(required = false) String game,
			@RequestParam(required = false) String author,
			@RequestParam(required = false) Integer minMembers,
			@RequestParam(required = false) Integer maxMembers,
			@RequestParam(required = false) Integer minPosts,
			@RequestParam(required = false) Integer maxPosts,
			@RequestParam(defaultValue = "title") String sort,
			@RequestParam(defaultValue = "asc") String direction) {
		return forumService.search(title, game, author, minMembers, maxMembers, minPosts, maxPosts, sort, direction);
	}

	@GetMapping("/{id}")
	public ForumTopic getById(@PathVariable String id) {
		return forumService.getById(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ForumTopic create(@RequestBody ForumTopic topic) {
		return forumService.create(topic);
	}

	@PutMapping("/{id}")
	public ForumTopic update(@PathVariable String id, @RequestBody ForumTopic topic) {
		return forumService.update(id, topic);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable String id) {
		forumService.delete(id);
	}
}
