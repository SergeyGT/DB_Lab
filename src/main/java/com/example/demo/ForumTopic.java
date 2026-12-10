package com.example.demo;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("forum_topics")
public class ForumTopic {

	@Id
	private String id;
	private String title;
	private String game;
	private String author;
	private String description;
	private int memberCount;
	private int postCount;

	public ForumTopic() {
	}

	public ForumTopic(String title, String game, String author, String description, int memberCount, int postCount) {
		this.title = title;
		this.game = game;
		this.author = author;
		this.description = description;
		this.memberCount = memberCount;
		this.postCount = postCount;
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getGame() {
		return game;
	}

	public void setGame(String game) {
		this.game = game;
	}

	public String getAuthor() {
		return author;
	}

	public void setAuthor(String author) {
		this.author = author;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public int getMemberCount() {
		return memberCount;
	}

	public void setMemberCount(int memberCount) {
		this.memberCount = memberCount;
	}

	public int getPostCount() {
		return postCount;
	}

	public void setPostCount(int postCount) {
		this.postCount = postCount;
	}
}
