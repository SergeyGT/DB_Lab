package com.example.demo;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ForumService {

	private static final Set<String> SORT_FIELDS = Set.of("title", "game", "author", "memberCount", "postCount");
	private final MongoTemplate mongoTemplate;

	public ForumService(MongoTemplate mongoTemplate) {
		this.mongoTemplate = mongoTemplate;
	}

	public List<ForumTopic> search(String title, String game, String author,
			Integer minMembers, Integer maxMembers, Integer minPosts, Integer maxPosts,
			String sort, String direction) {
		seedIfEmpty();
		validateRange(minMembers, maxMembers);
		validateRange(minPosts, maxPosts);
		if (!SORT_FIELDS.contains(sort)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Недопустимое поле сортировки");
		}
		if (!direction.equalsIgnoreCase("asc") && !direction.equalsIgnoreCase("desc")) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Направление сортировки должно быть asc или desc");
		}

		Query query = new Query();
		addTextFilter(query, "title", title);
		addTextFilter(query, "game", game);
		addTextFilter(query, "author", author);
		addRangeFilter(query, "memberCount", minMembers, maxMembers);
		addRangeFilter(query, "postCount", minPosts, maxPosts);
		query.with(Sort.by(direction.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC, sort));
		return mongoTemplate.find(query, ForumTopic.class);
	}

	public ForumTopic getById(String id) {
		ForumTopic topic = mongoTemplate.findById(id, ForumTopic.class);
		if (topic == null) {
			throw notFound();
		}
		return topic;
	}

	public ForumTopic create(ForumTopic topic) {
		validate(topic);
		topic.setId(null);
		return mongoTemplate.insert(topic);
	}

	public ForumTopic update(String id, ForumTopic updatedTopic) {
		validate(updatedTopic);
		getById(id);
		updatedTopic.setId(id);
		return mongoTemplate.save(updatedTopic);
	}

	public void delete(String id) {
		ForumTopic topic = getById(id);
		mongoTemplate.remove(topic);
	}

	private synchronized void seedIfEmpty() {
		if (mongoTemplate.count(new Query(), ForumTopic.class) != 0) {
			return;
		}
		String[][] samples = {
				{"Ночной рейд", "World of Warcraft", "Арина", "Ищем игроков для вечерних рейдов и прохождения подземелий.", "482", "3260"},
				{"Азеротские хроники", "World of Warcraft", "Марк", "Обсуждаем лор, дополнения и любимые сюжетные линии.", "1260", "9140"},
				{"Путь охотника", "Monster Hunter Wilds", "Рэй", "Советы по охоте, билдам и экипировке для новичков.", "735", "4218"},
				{"Новая охота", "Monster Hunter Wilds", "Игорь", "Собираем отряд и делимся находками из мира игры.", "94", "682"},
				{"Пилоты Солнечной системы", "EVE Online", "Виктор", "Корпорация для спокойной игры и совместных экспедиций.", "3210", "28742"},
				{"Космическая экономика", "EVE Online", "Лана", "Торговля, производство и рыночные стратегии.", "820", "6701"},
				{"Тропой изгнанника", "Path of Exile 2", "Денис", "Обсуждаем лиги, билды и первые шаги в Рэкласте.", "1498", "12035"},
				{"Лаборатория билдов", "Path of Exile 2", "Мира", "Проверяем необычные сборки и делимся результатами.", "563", "7380"},
				{"Таверна искателей", "Baldur's Gate 3", "Элиан", "Прохождения, спутники и решения сложных квестов.", "2041", "19300"},
				{"Забытые королевства", "Baldur's Gate 3", "Саша", "Теории, секреты и обсуждение мира Забытых королевств.", "984", "8645"},
				{"Легенды Убежища", "Fallout 76", "Ника", "Строим лагеря, исследуем Пустошь и помогаем новичкам.", "1760", "15104"},
				{"Постъядерный клуб", "Fallout 76", "Глеб", "Обмен предметами и групповые вылазки по выходным.", "612", "5488"},
				{"Охотники за головами", "Monster Hunter Wilds", "Кай", "Играем вместе, обсуждаем монстров и тактики охоты.", "287", "1902"},
				{"Гильдия исследователей", "World of Warcraft", "Олег", "Достижения, коллекции и исследование Азерота.", "3490", "31422"},
				{"Станция дальнего космоса", "EVE Online", "Тимур", "Истории пилотов, флотские операции и освоение космоса.", "153", "1035"},
				{"Путь через Рэкласт", "Path of Exile 2", "Даша", "Ищем напарников для совместного прохождения кампании.", "221", "1480"},
				{"Кубики и драконы", "Baldur's Gate 3", "Роман", "Тактика боя, классы персонажей и игровые механики.", "1312", "10811"},
				{"Новая Калифорния", "Fallout 76", "Лев", "Обсуждаем события, обновления и атмосферу Fallout.", "871", "6932"},
				{"Волчья стая", "Monster Hunter Wilds", "Полина", "Дружное сообщество охотников любого уровня.", "64", "398"},
				{"Рыцари Штормграда", "World of Warcraft", "Илья", "Гильдия для прохождения актуального контента.", "2315", "20143"},
				{"Торговый маршрут", "EVE Online", "Ева", "Советы начинающим торговцам и обсуждение маршрутов.", "407", "3560"},
				{"Архив изгнанников", "Path of Exile 2", "Феликс", "База знаний сообщества: предметы, боссы и механики.", "2980", "24301"},
				{"Критический успех", "Baldur's Gate 3", "Таня", "Весёлые истории прохождений и полезные советы.", "746", "5991"},
				{"Радио Пустоши", "Fallout 76", "Макс", "Новости сообщества и рассказы из Аппалачии.", "1105", "9420"},
				{"Великие охотники", "Monster Hunter Wilds", "Вадим", "Сложные охоты и поиск опытных напарников.", "1874", "17650"},
				{"Драконий аспект", "World of Warcraft", "Алёна", "Советы по классам, профессиям и прокачке персонажей.", "572", "4603"},
				{"Флотская академия", "EVE Online", "Кирилл", "Помогаем освоиться в Новом Эдеме с нуля.", "2460", "22208"},
				{"Лига первопроходцев", "Path of Exile 2", "Зоя", "Общение и помощь во время новых игровых лиг.", "1103", "8107"},
				{"Костёр в лагере", "Baldur's Gate 3", "Миша", "Делимся скриншотами, модами и впечатлениями.", "359", "2484"},
				{"Строители убежищ", "Fallout 76", "Кира", "Идеи для строительства красивых лагерей.", "1922", "16918"},
				{"Охота без границ", "Monster Hunter Wilds", "Эмиль", "Международная команда для совместных сессий.", "518", "3910"},
				{"Аукцион Азерота", "World of Warcraft", "Ярослав", "Обсуждаем торговлю, профессии и заработок золота.", "939", "7866"},
				{"Звёздная карта", "EVE Online", "Ася", "Исследуем дальние уголки галактики вместе.", "1184", "10351"},
				{"Безумные эксперименты", "Path of Exile 2", "Стас", "Экспериментальные билды и необычные стратегии.", "85", "733"},
				{"Подземелья и секреты", "Baldur's Gate 3", "Вера", "Находим скрытые комнаты и редкие предметы.", "1688", "14360"},
				{"Патруль Аппалачии", "Fallout 76", "Дима", "Совместные события и помощь жителям Пустоши.", "474", "3126"}
		};
		for (String[] sample : samples) {
			mongoTemplate.insert(new ForumTopic(sample[0], sample[1], sample[2], sample[3],
					Integer.parseInt(sample[4]), Integer.parseInt(sample[5])));
		}
	}

	private void addTextFilter(Query query, String field, String value) {
		if (value != null && !value.isBlank()) {
			query.addCriteria(Criteria.where(field).regex(Pattern.quote(value.trim()), "i"));
		}
	}

	private void addRangeFilter(Query query, String field, Integer min, Integer max) {
		if (min != null || max != null) {
			Criteria criteria = Criteria.where(field);
			if (min != null) {
				criteria.gte(min);
			}
			if (max != null) {
				criteria.lte(max);
			}
			query.addCriteria(criteria);
		}
	}

	private void validateRange(Integer min, Integer max) {
		if (min != null && min < 0 || max != null && max < 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Числа не могут быть отрицательными");
		}
		if (min != null && max != null && min > max) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Минимум не может превышать максимум");
		}
	}

	private void validate(ForumTopic topic) {
		if (topic.getTitle() == null || topic.getTitle().isBlank()
				|| topic.getGame() == null || topic.getGame().isBlank()
				|| topic.getAuthor() == null || topic.getAuthor().isBlank()
				|| topic.getDescription() == null || topic.getDescription().isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Заполните все текстовые поля");
		}
		if (topic.getMemberCount() < 0 || topic.getPostCount() < 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Числа не могут быть отрицательными");
		}
	}

	private ResponseStatusException notFound() {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, "Сообщество не найдено");
	}
}
