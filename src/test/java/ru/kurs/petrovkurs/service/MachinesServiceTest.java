package ru.kurs.petrovkurs.service;

import org.junit.jupiter.api.*;
import ru.kurs.petrovkurs.model.Machines;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class MachinesServiceTest {

    private MachinesService machinesService;
    private List<Long> createdMachineIds; // Храним ID созданных станков

    @BeforeEach
    void setUp() {
        machinesService = new MachinesService();
        createdMachineIds = new ArrayList<>();
    }

    @AfterEach
    void tearDown() {
        // Удаляем все станки, созданные в тесте
        for (Long id : createdMachineIds) {
            try {
                machinesService.deleteById(id);
            } catch (Exception e) {
                // Игнорируем ошибки при удалении
            }
        }
        createdMachineIds.clear();
    }

    private Machines createTestMachine(String model, String invNumber) {
        Machines machine = new Machines();
        machine.setModel(model);
        machine.setInvNumber(invNumber);
        machine.setCommissionedAt(LocalDate.of(2023, 1, 15));
        return machine;
    }

    private void saveAndTrack(Machines machine) {
        machinesService.save(machine);
        // Находим сохраненный станок и сохраняем его ID
        List<Machines> allMachines = machinesService.findAll();
        for (Machines m : allMachines) {
            if (m.getModel().equals(machine.getModel()) &&
                    m.getInvNumber().equals(machine.getInvNumber())) {
                createdMachineIds.add(m.getMachinesId());
                break;
            }
        }
    }

    @Test
    @Order(1)
    @DisplayName("Тест сохранения нового станка - должен сохранить успешно")
    void testSaveNewMachine_Success() {
        // Arrange
        Machines newMachine = createTestMachine("Тестовый станок 52", "TEST-INV-00152");

        // Act
        saveAndTrack(newMachine);

        // Assert
        List<Machines> allMachines = machinesService.findAll();

        // Ищем наш станок среди всех
        Machines savedMachine = allMachines.stream()
                .filter(m -> "Тестовый станок 52".equals(m.getModel()))
                .findFirst()
                .orElse(null);

        assertNotNull(savedMachine, "Станок должен быть найден");
        assertEquals("Тестовый станок 52", savedMachine.getModel());
        assertEquals("TEST-INV-00152", savedMachine.getInvNumber());
        assertEquals(LocalDate.of(2023, 1, 15), savedMachine.getCommissionedAt());
    }


    @Test
    @Order(2)
    @DisplayName("Тест сохранения нескольких уникальных станков")
    void testSaveMultipleUniqueMachines_Success() {
        // Arrange
        Machines machine1 = createTestMachine("Станок-1-52", "INV-1-52");
        Machines machine2 = createTestMachine("Станок-2-52", "INV-2-52");

        // Act
        saveAndTrack(machine1);
        saveAndTrack(machine2);

        // Assert - ищем наши станки
        List<Machines> allMachines = machinesService.findAll();

        long ourMachinesCount = allMachines.stream()
                .filter(m -> m.getModel().contains("52"))
                .count();

        assertEquals(2, ourMachinesCount, "Должно быть сохранено 2 тестовых станка");
    }

    @Test
    @Order(3)
    @DisplayName("Тест удаления станка по объекту - должен удалить успешно")
    void testDeleteMachineByObject_Success() {
        // Arrange
        Machines newMachine = createTestMachine("Для удаления 52", "DELETE-TEST-52");
        saveAndTrack(newMachine);

        // Находим сохраненный станок
        Machines toDelete = machinesService.findAll().stream()
                .filter(m -> "Для удаления 52".equals(m.getModel()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Станок не найден для удаления"));

        // Убираем из списка для автоочистки, т.к. удаляем вручную
        createdMachineIds.remove(toDelete.getMachinesId());

        // Act
        machinesService.delete(toDelete);

        // Assert - проверяем, что станок удален
        Machines afterDelete = machinesService.findOne(toDelete.getMachinesId());
        assertNull(afterDelete, "Станок должен быть удален");
    }





}