package ru.kurs.petrovkurs.service;

import org.junit.jupiter.api.*;
import ru.kurs.petrovkurs.model.*;
import ru.kurs.petrovkurs.service.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class MaintenanceScheduleServiceTest {

    private MaintenanceScheduleService maintenanceScheduleService;
    private MachinesService machinesService;
    private MaintenanceTypesService maintenanceTypesService;

    private List<MaintenanceSchedule> createdSchedules; // Храним созданные графики
    private List<Long> createdMachineIds; // Храним ID созданных станков
    private List<Long> createdTypeIds; // Храним ID созданных видов ТО

    @BeforeEach
    void setUp() {
        maintenanceScheduleService = new MaintenanceScheduleService();
        machinesService = new MachinesService();
        maintenanceTypesService = new MaintenanceTypesService();

        createdSchedules = new ArrayList<>();
        createdMachineIds = new ArrayList<>();
        createdTypeIds = new ArrayList<>();
    }

    @AfterEach
    void tearDown() {
        // Удаляем все графики, созданные в тесте
        for (MaintenanceSchedule schedule : createdSchedules) {
            try {
                maintenanceScheduleService.delete(schedule);
            } catch (Exception e) {
                // Игнорируем ошибки при удалении
            }
        }
        createdSchedules.clear();

        // Удаляем созданные станки
        for (Long id : createdMachineIds) {
            try {
                machinesService.deleteById(id);
            } catch (Exception e) {
                // Игнорируем ошибки
            }
        }
        createdMachineIds.clear();

        // Удаляем созданные виды ТО
        for (Long id : createdTypeIds) {
            try {
                maintenanceTypesService.deleteById(id);
            } catch (Exception e) {
                // Игнорируем ошибки
            }
        }
        createdTypeIds.clear();
    }

    private Machines createAndSaveTestMachine(String model, String invNumber) {
        Machines machine = new Machines();
        machine.setModel(model);
        machine.setInvNumber(invNumber);
        machine.setCommissionedAt(LocalDate.now());

        machinesService.save(machine);

        // Находим сохраненный станок
        List<Machines> allMachines = machinesService.findAll();
        for (Machines m : allMachines) {
            if (m.getModel().equals(machine.getModel()) &&
                    m.getInvNumber().equals(machine.getInvNumber())) {
                createdMachineIds.add(m.getMachinesId());
                return m;
            }
        }
        return null;
    }

    private MaintenanceTypes createAndSaveTestType(String name, Long intervalDays) {
        MaintenanceTypes type = new MaintenanceTypes();
        type.setName_(name);
        type.setIntervalDays(intervalDays);

        maintenanceTypesService.save(type);

        // Находим сохраненный вид ТО
        List<MaintenanceTypes> allTypes = maintenanceTypesService.findAll();
        for (MaintenanceTypes t : allTypes) {
            if (t.getName_().equals(type.getName_()) &&
                    t.getIntervalDays().equals(type.getIntervalDays())) {
                createdTypeIds.add(t.getMaintenanceTypesId());
                return t;
            }
        }
        return null;
    }

    private MaintenanceSchedule createTestSchedule(Machines machine, MaintenanceTypes type,
                                                   LocalDate lastDone, LocalDate nextDue) {
        MaintenanceSchedule schedule = new MaintenanceSchedule();
        schedule.setMachines(machine);
        schedule.setType(type);
        schedule.setLastDone(lastDone);
        schedule.setNextDue(nextDue);
        return schedule;
    }

    @Test
    @Order(1)
    @DisplayName("Тест сохранения нового графика ТО - должен сохранить успешно")
    void testSaveNewMaintenanceSchedule_Success() {
        // Arrange
        Machines testMachine = createAndSaveTestMachine("Тестовый станок 52", "TEST-MACH-52");
        MaintenanceTypes testType = createAndSaveTestType("Ежемесячное ТО", 30L);

        LocalDate lastDone = LocalDate.of(2024, 1, 15);
        LocalDate nextDue = LocalDate.of(2024, 2, 15);

        MaintenanceSchedule newSchedule = createTestSchedule(testMachine, testType, lastDone, nextDue);

        // Act
        maintenanceScheduleService.save(newSchedule);
        createdSchedules.add(newSchedule);

        // Assert
        List<MaintenanceSchedule> allSchedules = maintenanceScheduleService.findAll();

        // Ищем наш график среди всех
        MaintenanceSchedule savedSchedule = allSchedules.stream()
                .filter(s -> s.getMachines().getModel().equals("Тестовый станок 52") &&
                        s.getType().getName_().equals("Ежемесячное ТО"))
                .findFirst()
                .orElse(null);

        assertNotNull(savedSchedule, "График ТО должен быть найден");
        assertEquals("Тестовый станок 52", savedSchedule.getMachines().getModel());
        assertEquals("Ежемесячное ТО", savedSchedule.getType().getName_());
        assertEquals(lastDone, savedSchedule.getLastDone());
        assertEquals(nextDue, savedSchedule.getNextDue());
    }

    @Test
    @Order(2)
    @DisplayName("Тест сохранения нескольких графиков ТО для разных станков")
    void testSaveMultipleSchedules_Success() {
        // Arrange
        Machines machine1 = createAndSaveTestMachine("Станок-А-52", "MACH-A-52");
        Machines machine2 = createAndSaveTestMachine("Станок-Б-52", "MACH-B-52");

        MaintenanceTypes type1 = createAndSaveTestType("Ежеквартальное ТО", 90L);
        MaintenanceTypes type2 = createAndSaveTestType("Ежегодное ТО", 365L);

        LocalDate today = LocalDate.now();

        MaintenanceSchedule schedule1 = createTestSchedule(machine1, type1,
                today.minusDays(10), today.plusDays(80));
        MaintenanceSchedule schedule2 = createTestSchedule(machine2, type2,
                today.minusMonths(2), today.plusMonths(10));

        // Act
        maintenanceScheduleService.save(schedule1);
        maintenanceScheduleService.save(schedule2);

        createdSchedules.add(schedule1);
        createdSchedules.add(schedule2);

        // Assert
        List<MaintenanceSchedule> allSchedules = maintenanceScheduleService.findAll();

        long ourSchedulesCount = allSchedules.stream()
                .filter(s -> s.getMachines().getModel().contains("52"))
                .count();

        assertEquals(2, ourSchedulesCount, "Должно быть сохранено 2 тестовых графика ТО");

        // Проверяем что графики сохранились с правильными данными
        MaintenanceSchedule savedSchedule1 = allSchedules.stream()
                .filter(s -> s.getMachines().getModel().equals("Станок-А-52"))
                .findFirst()
                .orElse(null);

        MaintenanceSchedule savedSchedule2 = allSchedules.stream()
                .filter(s -> s.getMachines().getModel().equals("Станок-Б-52"))
                .findFirst()
                .orElse(null);

        assertNotNull(savedSchedule1, "График для Станка-А должен быть найден");
        assertNotNull(savedSchedule2, "График для Станка-Б должен быть найден");
        assertEquals(90L, savedSchedule1.getType().getIntervalDays());
        assertEquals(365L, savedSchedule2.getType().getIntervalDays());
    }

    @Test
    @Order(3)
    @DisplayName("Тест удаления графика ТО - должен удалить успешно")
    void testDeleteMaintenanceSchedule_Success() {
        // Arrange
        Machines testMachine = createAndSaveTestMachine("Станок для удаления 52", "DELETE-MACH-52");
        MaintenanceTypes testType = createAndSaveTestType("ТО для удаления", 60L);

        LocalDate lastDone = LocalDate.of(2024, 3, 1);
        LocalDate nextDue = LocalDate.of(2024, 5, 1);

        MaintenanceSchedule scheduleToDelete = createTestSchedule(testMachine, testType, lastDone, nextDue);

        maintenanceScheduleService.save(scheduleToDelete);

        // Находим сохраненный график (поскольку у MaintenanceSchedule нет ID, ищем по содержимому)
        List<MaintenanceSchedule> allSchedulesBefore = maintenanceScheduleService.findAll();
        MaintenanceSchedule savedSchedule = allSchedulesBefore.stream()
                .filter(s -> s.getMachines().getModel().equals("Станок для удаления 52") &&
                        s.getType().getName_().equals("ТО для удаления"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("График не найден для удаления"));

        // Запоминаем для проверки после удаления
        String machineModel = savedSchedule.getMachines().getModel();
        String typeName = savedSchedule.getType().getName_();

        // Act
        maintenanceScheduleService.delete(savedSchedule);

        // Assert - проверяем, что график удален
        List<MaintenanceSchedule> allSchedulesAfter = maintenanceScheduleService.findAll();

        MaintenanceSchedule afterDelete = allSchedulesAfter.stream()
                .filter(s -> s.getMachines().getModel().equals(machineModel) &&
                        s.getType().getName_().equals(typeName))
                .findFirst()
                .orElse(null);

        assertNull(afterDelete, "График ТО должен быть удален");

        // Убедимся что количество графиков уменьшилось
        long schedulesCountBefore = allSchedulesBefore.stream()
                .filter(s -> s.getMachines().getModel().contains("52"))
                .count();

        long schedulesCountAfter = allSchedulesAfter.stream()
                .filter(s -> s.getMachines().getModel().contains("52"))
                .count();

        assertEquals(schedulesCountBefore - 1, schedulesCountAfter,
                "Количество графиков должно уменьшиться на 1 после удаления");
    }
}