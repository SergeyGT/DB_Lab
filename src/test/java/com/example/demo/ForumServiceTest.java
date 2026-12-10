package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ForumServiceTest {

	@Mock
	private MongoTemplate mongoTemplate;

	@InjectMocks
	private ForumService forumService;

	@BeforeEach
	void keepSeedDataFromBeingInserted() {
		when(mongoTemplate.count(any(Query.class), eq(ForumTopic.class))).thenReturn(1L);
	}

	@Test
	void combinesTextAndNumericFiltersWithDatabaseSorting() {
		when(mongoTemplate.find(any(Query.class), eq(ForumTopic.class))).thenReturn(List.of());

		forumService.search("shadow", "EVE", "Mira", 20, 90, 100, 500, "postCount", "desc");

		ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
		verify(mongoTemplate).find(queryCaptor.capture(), eq(ForumTopic.class));
		Query query = queryCaptor.getValue();
		Document filters = query.getQueryObject();

		assertTrue(filters.containsKey("title"));
		assertTrue(filters.containsKey("game"));
		assertTrue(filters.containsKey("author"));
		assertEquals(20, ((Document) filters.get("memberCount")).get("$gte"));
		assertEquals(90, ((Document) filters.get("memberCount")).get("$lte"));
		assertEquals(100, ((Document) filters.get("postCount")).get("$gte"));
		assertEquals(500, ((Document) filters.get("postCount")).get("$lte"));
		assertEquals(-1, query.getSortObject().getInteger("postCount"));
	}

	@Test
	void rejectsReversedNumericRange() {
		assertThrows(ResponseStatusException.class,
				() -> forumService.search(null, null, null, 100, 10, null, null, "title", "asc"));
	}
}
