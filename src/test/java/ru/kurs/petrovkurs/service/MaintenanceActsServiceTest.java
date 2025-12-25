package ru.kurs.petrovkurs.service;

import org.junit.jupiter.api.*;
import ru.kurs.petrovkurs.model.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class MaintenanceActsServiceTest {

    private MaintenanceActsService maintenanceActsService;
    private MachinesService machinesService;
    private MaintenanceTypesService maintenanceTypesService;

    private List<Long> createdActIds; // Храним ID созданных актов
    private List<Long> createdMachineIds; // Храним ID созданных станков
    private List<Long> createdTypeIds; // Храним ID созданных видов ТО

    @BeforeEach
    void setUp() {
        maintenanceActsService = new MaintenanceActsService();
        machinesService = new MachinesService();
        maintenanceTypesService = new MaintenanceTypesService();

        createdActIds = new ArrayList<>();
        createdMachineIds = new ArrayList<>();
        createdTypeIds = new ArrayList<>();
    }

    @AfterEach
    void tearDown() {
        // Очистка в правильном порядке: сначала акты, потом зависимости
        cleanupCreatedData();
    }

    private void cleanupCreatedData() {
        // Удаляем все акты, созданные в тесте
        for (Long id : createdActIds) {
            try {
                // Используем deleteById вместо delete по объекту
                maintenanceActsService.deleteById(id);
            } catch (Exception e) {
                // Игнорируем ошибки при удалении
            }
        }
        createdActIds.clear();

        // Удаляем созданные виды ТО
        for (Long id : createdTypeIds) {
            try {
                maintenanceTypesService.deleteById(id);
            } catch (Exception e) {
                // Игнорируем ошибки
            }
        }
        createdTypeIds.clear();

        // Удаляем созданные станки
        for (Long id : createdMachineIds) {
            try {
                machinesService.deleteById(id);
            } catch (Exception e) {
                // Игнорируем ошибки
            }
        }
        createdMachineIds.clear();
    }

    @Test
    @Order(1)
    @DisplayName("Тест сохранения нового акта ТО - должен сохранить успешно")
    void testSaveNewAct_Success() {


        // Создаем и сохраняем станок
        Machines machine = new Machines();
        machine.setModel("Тестовый станок 53");
        machine.setInvNumber("TEST-MACH-53");
        machine.setCommissionedAt(LocalDate.now());
        machinesService.save(machine);

        // Находим сохраненный станок
        Machines savedMachine = machinesService.findAll().stream()
                .filter(m -> m.getModel().equals(machine.getModel()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Станок не сохранен"));
        createdMachineIds.add(savedMachine.getMachinesId());

        // Создаем и сохраняем вид ТО
        MaintenanceTypes type = new MaintenanceTypes();
        type.setName_("Тестовое ТО 53" );
        type.setIntervalDays(30L);
        maintenanceTypesService.save(type);

        // Находим сохраненный вид ТО
        MaintenanceTypes savedType = maintenanceTypesService.findAll().stream()
                .filter(t -> t.getName_().equals(type.getName_()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Вид ТО не сохранен"));
        createdTypeIds.add(savedType.getMaintenanceTypesId());

        // Создаем акт ТО
        MaintenanceActs act = new MaintenanceActs();
        act.setMachines(savedMachine);
        act.setMaintenanceTypes(savedType);
        act.setDate_(LocalDate.of(2024, 1, 15));
        act.setEngineer("Инженер 53");
        act.setNotes("Замечания 53");
        act.setSigned(true);

        // Act
        maintenanceActsService.save(act);

        // Находим сохраненный акт
        MaintenanceActs savedAct = maintenanceActsService.findAll().stream()
                .filter(a -> a.getEngineer().equals("Инженер 53" ))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Акт не сохранен"));
        createdActIds.add(savedAct.getMaintenanceActsId());

        // Assert
        assertNotNull(savedAct, "Акт ТО должен быть найден");
        assertEquals("Инженер 53", savedAct.getEngineer());
        assertEquals("Тестовый станок 53", savedAct.getMachines().getModel());
        assertEquals("Тестовое ТО 53", savedAct.getType().getName_());
        assertEquals(LocalDate.of(2024, 1, 15), savedAct.getDate_());
        assertEquals("Замечания 53", savedAct.getNotes());
        assertTrue(savedAct.getSigned());
    }

    @Test
    @Order(2)
    @DisplayName("Тест сохранения нескольких актов ТО")
    void testSaveMultipleActs_Success() {
        // Arrange - создаем уникальные тестовые данные
        String timestamp = "55";

        // Создаем и сохраняем два станка
        Machines machine1 = new Machines();
        machine1.setModel("Станок-А-" + timestamp);
        machine1.setInvNumber("MACH-A-" + timestamp);
        machine1.setCommissionedAt(LocalDate.now());
        machinesService.save(machine1);

        Machines machine2 = new Machines();
        machine2.setModel("Станок-Б-" + timestamp);
        machine2.setInvNumber("MACH-B-" + timestamp);
        machine2.setCommissionedAt(LocalDate.now());
        machinesService.save(machine2);

        // Находим сохраненные станки
        Machines savedMachine1 = machinesService.findAll().stream()
                .filter(m -> m.getModel().equals("Станок-А-" + timestamp))
                .findFirst()
                .orElseThrow();
        createdMachineIds.add(savedMachine1.getMachinesId());

        Machines savedMachine2 = machinesService.findAll().stream()
                .filter(m -> m.getModel().equals("Станок-Б-" + timestamp))
                .findFirst()
                .orElseThrow();
        createdMachineIds.add(savedMachine2.getMachinesId());

        // Создаем и сохраняем два вида ТО
        MaintenanceTypes type1 = new MaintenanceTypes();
        type1.setName_("ТО-А-" + timestamp);
        type1.setIntervalDays(30L);
        maintenanceTypesService.save(type1);

        MaintenanceTypes type2 = new MaintenanceTypes();
        type2.setName_("ТО-Б-" + timestamp);
        type2.setIntervalDays(90L);
        maintenanceTypesService.save(type2);

        // Находим сохраненные виды ТО
        MaintenanceTypes savedType1 = maintenanceTypesService.findAll().stream()
                .filter(t -> t.getName_().equals("ТО-А-" + timestamp))
                .findFirst()
                .orElseThrow();
        createdTypeIds.add(savedType1.getMaintenanceTypesId());

        MaintenanceTypes savedType2 = maintenanceTypesService.findAll().stream()
                .filter(t -> t.getName_().equals("ТО-Б-" + timestamp))
                .findFirst()
                .orElseThrow();
        createdTypeIds.add(savedType2.getMaintenanceTypesId());

        // Создаем два акта ТО
        MaintenanceActs act1 = new MaintenanceActs();
        act1.setMachines(savedMachine1);
        act1.setMaintenanceTypes(savedType1);
        act1.setDate_(LocalDate.of(2024, 2, 15));
        act1.setEngineer("Инженер Петров " + timestamp);
        act1.setNotes("Замечания 1 " + timestamp);
        act1.setSigned(true);

        MaintenanceActs act2 = new MaintenanceActs();
        act2.setMachines(savedMachine2);
        act2.setMaintenanceTypes(savedType2);
        act2.setDate_(LocalDate.of(2024, 3, 15));
        act2.setEngineer("Инженер Сидоров " + timestamp);
        act2.setNotes("Замечания 2 " + timestamp);
        act2.setSigned(true);

        // Act
        maintenanceActsService.save(act1);
        maintenanceActsService.save(act2);

        // Находим сохраненные акты
        MaintenanceActs savedAct1 = maintenanceActsService.findAll().stream()
                .filter(a -> a.getEngineer().equals("Инженер Петров " + timestamp))
                .findFirst()
                .orElseThrow();
        createdActIds.add(savedAct1.getMaintenanceActsId());

        MaintenanceActs savedAct2 = maintenanceActsService.findAll().stream()
                .filter(a -> a.getEngineer().equals("Инженер Сидоров " + timestamp))
                .findFirst()
                .orElseThrow();
        createdActIds.add(savedAct2.getMaintenanceActsId());

        // Assert
        assertEquals(2, createdActIds.size(), "Должно быть сохранено 2 тестовых акта ТО");
        assertEquals("Станок-А-" + timestamp, savedAct1.getMachines().getModel());
        assertEquals("Станок-Б-" + timestamp, savedAct2.getMachines().getModel());
    }


}