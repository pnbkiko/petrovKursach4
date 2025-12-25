package ru.kurs.petrovkurs.service;

import org.junit.jupiter.api.*;
import ru.kurs.petrovkurs.model.MaintenanceTypes;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class MaintenanceTypesServiceTest {

    private MaintenanceTypesService typesService;
    private List<Long> createdTypeIds; // Храним ID созданных видов ТО

    @BeforeEach
    void setUp() {
        typesService = new MaintenanceTypesService();
        createdTypeIds = new ArrayList<>();
    }

    @AfterEach
    void tearDown() {
        // Удаляем все виды ТО, созданные в тесте
        for (Long id : createdTypeIds) {
            try {
                typesService.deleteById(id);
            } catch (Exception e) {
                // Игнорируем ошибки при удалении
            }
        }
        createdTypeIds.clear();
    }

    private MaintenanceTypes createTestType(String name, Long intervalDays) {
        MaintenanceTypes type = new MaintenanceTypes();
        type.setName_(name);
        type.setIntervalDays(intervalDays);
        return type;
    }

    private void saveAndTrack(MaintenanceTypes type) {
        typesService.save(type);

        // Находим сохраненный вид ТО и сохраняем его ID
        List<MaintenanceTypes> allTypes = typesService.findAll();
        for (MaintenanceTypes t : allTypes) {
            if (t.getName_().equals(type.getName_())) {
                createdTypeIds.add(t.getMaintenanceTypesId());
                break;
            }
        }
    }

    @Test
    @Order(1)
    @DisplayName("Тест сохранения нового вида ТО - должен сохранить успешно")
    void testSaveNewType_Success() {
        // Arrange
        MaintenanceTypes newType = createTestType("Ежемесячное ТО 52", 30L);

        // Act
        saveAndTrack(newType);

        // Assert
        List<MaintenanceTypes> allTypes = typesService.findAll();

        // Ищем наш вид ТО среди всех
        MaintenanceTypes savedType = allTypes.stream()
                .filter(t -> "Ежемесячное ТО 52".equals(t.getName_()))
                .findFirst()
                .orElse(null);

        assertNotNull(savedType, "Вид ТО должен быть найден");
        assertEquals("Ежемесячное ТО 52", savedType.getName_());
        assertEquals(30L, savedType.getIntervalDays());
        assertNotNull(savedType.getMaintenanceTypesId(), "ID должен быть присвоен");
    }

    @Test
    @Order(2)
    @DisplayName("Тест сохранения нескольких видов ТО")
    void testSaveMultipleTypes_Success() {
        // Arrange
        MaintenanceTypes type1 = createTestType("Ежедневное ТО 52", 1L);
        MaintenanceTypes type2 = createTestType("Еженедельное ТО 52", 7L);
        MaintenanceTypes type3 = createTestType("Ежеквартальное ТО 52", 90L);

        // Act
        saveAndTrack(type1);
        saveAndTrack(type2);
        saveAndTrack(type3);

        // Assert - ищем наши виды ТО
        List<MaintenanceTypes> allTypes = typesService.findAll();

        long ourTypesCount = allTypes.stream()
                .filter(t -> t.getName_().contains("52"))
                .count();

        assertEquals(3, ourTypesCount, "Должно быть сохранено 3 тестовых вида ТО");
    }
    @Test
    @Order(3)
    @DisplayName("Тест удаления вида ТО по объекту - должен удалить успешно")
    void testDeleteTypeByObject_Success() {
        // Arrange
        MaintenanceTypes newType = createTestType("Вид ТО для удаления 52", 60L);
        saveAndTrack(newType);

        // Находим сохраненный вид ТО
        MaintenanceTypes toDelete = typesService.findAll().stream()
                .filter(t -> "Вид ТО для удаления 52".equals(t.getName_()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Вид ТО не найден для удаления"));

        Long typeId = toDelete.getMaintenanceTypesId();

        // Убираем из списка для автоочистки, т.к. удаляем вручную
        createdTypeIds.remove(typeId);

        // Act
        typesService.delete(toDelete);

        // Assert - проверяем, что вид ТО удален
        MaintenanceTypes afterDelete = typesService.findOne(typeId);
        assertNull(afterDelete, "Вид ТО должен быть удален");

        // Проверяем, что его нет в списке по названию
        boolean stillExists = typesService.findAll().stream()
                .anyMatch(t -> "Вид ТО для удаления 52".equals(t.getName_()));
        assertFalse(stillExists, "Вид ТО не должен больше существовать");
    }


}