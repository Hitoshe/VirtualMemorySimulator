package com.example.plugins;

// Файл: MemoryManager.java
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

// Этот класс будет моим главным менеджером памяти.
// Он отвечает за инициализацию, заполнение пространств и работу с файлом таблицы страниц.
public class MemoryManager {

    // Здесь я буду хранить свою таблицу страниц в виде списка объектов PageTableEntry.
    private List<PageTableEntry> pageTable;

    // Константа для имени файла, чтобы не ошибиться в написании.
    private static final String PAGE_TABLE_FILE = "page_table.txt";

    // Параметры системы, которые задам при инициализации.
    private int pageSizeBytes; // Размер страницы в байтах
    private int ramSizeBytes;    // Объем ОЗУ в байтах
    private int numVirtualPages; // Количество виртуальных страниц
    private int numPhysicalPages; // Количество физических страниц
    private int offsetBits; // Количество бит для смещения

    // Это размер всего виртуального адресного пространства для 16-битной системы (2^16).
    private static final int VIRTUAL_ADDRESS_SPACE_SIZE = 65536;

    // Конструктор менеджера.
    // При создании объекта я сразу пытаюсь загрузить таблицу страниц из файла.
    public MemoryManager() {
        this.pageTable = new ArrayList<>();
        loadPageTableFromFile();
    }

    // Этот метод я вызываю для инициализации или переинициализации памяти.
    public void initializeAndFillMemory(int pageSizeKB, int ramSizeKB) {
        // Сначала перевожу килобайты в байты.
        this.pageSizeBytes = pageSizeKB * 1024;
        this.ramSizeBytes = ramSizeKB * 1024;

        // Проверяю, является ли размер страницы степенью двойки. Это стандартное требование.
        if ((pageSizeBytes & (pageSizeBytes - 1)) != 0) {
            System.out.println("Ошибка: Размер страницы должен быть степенью двойки (1, 2, 4, 8...).");
            return;
        }

        // Рассчитываю ключевые параметры системы.
        this.numVirtualPages = VIRTUAL_ADDRESS_SPACE_SIZE / pageSizeBytes;
        this.numPhysicalPages = this.ramSizeBytes / pageSizeBytes;
        // Количество бит для смещения я нахожу через логарифм по основанию 2 от размера страницы.
        this.offsetBits = (int) (Math.log(pageSizeBytes) / Math.log(2));

        System.out.println("--- Параметры системы ---");
        System.out.println("Размер страницы: " + pageSizeBytes + " байт");
        System.out.println("Объем ОЗУ: " + ramSizeBytes + " байт");
        System.out.println("Всего виртуальных страниц: " + numVirtualPages);
        System.out.println("Всего физических страниц (кадров): " + numPhysicalPages);
        System.out.println("Бит для смещения: " + offsetBits);
        System.out.println("Бит для номера страницы: " + (16 - offsetBits));
        System.out.println("--------------------------");

        // Теперь я сгенерирую новую таблицу страниц.
        generatePageTable();
        // И сразу же сохраню ее в файл.
        savePageTableToFile();
        System.out.println("Память успешно инициализирована, таблица страниц сгенерирована и сохранена.");
    }

    // Метод для генерации таблицы страниц.
    private void generatePageTable() {
        // Очищаю старую таблицу перед созданием новой.
        pageTable.clear();
        Random random = new Random();

        // Я создаю список доступных физических кадров, чтобы случайно их распределять.
        List<Integer> availablePhysicalFrames = new ArrayList<>();
        for (int i = 0; i < numPhysicalPages; i++) {
            availablePhysicalFrames.add(i);
        }
        // Перемешиваю список для случайности.
        Collections.shuffle(availablePhysicalFrames);

        // Прохожу по всем возможным виртуальным страницам.
        for (int i = 0; i < numVirtualPages; i++) {
            // Я хочу, чтобы не все страницы были в памяти, для симуляции Page Fault.
            // Пусть примерно 70% страниц будут в памяти.
            // Также я проверю, есть ли еще свободные физические кадры.
            if (!availablePhysicalFrames.isEmpty() && random.nextDouble() < 0.7) {
                // Страница присутствует в памяти.
                // Беру первый доступный физический кадр из перемешанного списка.
                int physicalFrame = availablePhysicalFrames.remove(0);
                // Добавляю запись в таблицу: вирт. страница `i` отображается на физ. кадр `physicalFrame`, бит присутствия 1.
                pageTable.add(new PageTableEntry(i, 1, physicalFrame));
            } else {
                // Страница отсутствует в памяти.
                // В качестве номера физического кадра я ставлю -1, это просто для обозначения.
                // Главное, что бит присутствия равен 0.
                pageTable.add(new PageTableEntry(i, 0, -1));
            }
        }
    }

    // Метод для сохранения таблицы в текстовый файл.
    public void savePageTableToFile() {
        // Я использую try-with-resources, чтобы файл точно закрылся после записи.
        try (PrintWriter writer = new PrintWriter(PAGE_TABLE_FILE)) {
            // Сначала я запишу метаданные, они нужны моему MMU для расчетов.
            writer.println("PageSizeBits:" + offsetBits);
            // Затем пишу заголовок для наглядности.
            writer.println("VirtPage,Present,PhysPage");
            // И теперь прохожу по каждой записи в таблице и записываю ее в файл.
            for (PageTableEntry entry : pageTable) {
                writer.println(entry.virtualPageNumber() + "," + entry.presenceBit() + "," + entry.physicalPageNumber());
            }
        } catch (IOException e) {
            System.err.println("Ошибка при сохранении таблицы страниц в файл: " + e.getMessage());
        }
    }

    // Метод для загрузки таблицы из файла при старте программы.
    private void loadPageTableFromFile() {
        File file = new File(PAGE_TABLE_FILE);
        if (!file.exists()) {
            // Если файла нет, значит, это первый запуск. Просто выхожу.
            return;
        }

        try {
            // Я читаю все строки из файла.
            List<String> lines = Files.readAllLines(Paths.get(PAGE_TABLE_FILE));
            if (lines.size() < 2) { // Должны быть как минимум метаданные и заголовок
                System.out.println("Файл таблицы страниц пуст или поврежден. Начну с чистого листа.");
                return;
            }

            // Парсю первую строку с метаданными.
            this.offsetBits = Integer.parseInt(lines.get(0).split(":")[1]);
            this.pageSizeBytes = (int) Math.pow(2, offsetBits);
            this.numVirtualPages = VIRTUAL_ADDRESS_SPACE_SIZE / pageSizeBytes;

            // Очищаю текущую таблицу и заполняю ее данными из файла.
            pageTable.clear();
            // Я пропускаю первые две строки (метаданные и заголовок).
            for (int i = 2; i < lines.size(); i++) {
                String[] parts = lines.get(i).split(",");
                int vpn = Integer.parseInt(parts[0]);
                int present = Integer.parseInt(parts[1]);
                int pfn = Integer.parseInt(parts[2]);
                pageTable.add(new PageTableEntry(vpn, present, pfn));
            }
            System.out.println("Таблица страниц успешно загружена из файла " + PAGE_TABLE_FILE);
        } catch (Exception e) {
            System.err.println("Ошибка при загрузке таблицы страниц: " + e.getMessage());
            // Если что-то пошло не так, лучше я начну с пустой таблицы.
            pageTable.clear();
        }
    }

    // Методы для отображения информации.
    public void displayVirtualAddressSpace() {
        if (pageTable.isEmpty()) {
            System.out.println("Память не инициализирована.");
            return;
        }
        System.out.println("\n--- Отображение виртуального адресного пространства ---");
        for (int i = 0; i < numVirtualPages; i++) {
            System.out.printf("Виртуальная страница %d (Адреса %d - %d)\n",
                    i, i * pageSizeBytes, (i + 1) * pageSizeBytes - 1);
        }
    }

    public void displayPhysicalAddressSpace() {
        if (pageTable.isEmpty()) {
            System.out.println("Память не инициализирована.");
            return;
        }
        // Мне нужно найти максимальный номер физического кадра, чтобы знать, сколько их отображать.
        int maxPhysicalPage = pageTable.stream()
                .mapToInt(PageTableEntry::physicalPageNumber)
                .max()
                .orElse(-1);

        if (maxPhysicalPage == -1) {
            System.out.println("Физическая память не заполнена.");
            return;
        }

        System.out.println("\n--- Отображение физического адресного пространства ---");
        for (int i = 0; i <= maxPhysicalPage; i++) {
            System.out.printf("Физический кадр %d (Адреса %d - %d)\n",
                    i, i * pageSizeBytes, (i + 1) * pageSizeBytes - 1);
        }
    }

    public void displayOccupiedVirtualAddresses() {
        if (pageTable.isEmpty()) {
            System.out.println("Память не инициализирована.");
            return;
        }
        System.out.println("\n--- Отображение занятых виртуальных адресов (страниц) ---");
        pageTable.stream()
                .filter(entry -> entry.presenceBit() == 1) // Фильтрую только те, что в памяти
                .forEach(entry -> System.out.printf("Виртуальная страница %d\n", entry.virtualPageNumber()));
    }

    public void displayOccupiedPhysicalAddresses() {
        if (pageTable.isEmpty()) {
            System.out.println("Память не инициализирована.");
            return;
        }
        System.out.println("\n--- Отображение занятых физических адресов (кадров) ---");
        pageTable.stream()
                .filter(entry -> entry.presenceBit() == 1) // Фильтрую только те, что в памяти
                .sorted((a, b) -> Integer.compare(a.physicalPageNumber(), b.physicalPageNumber())) // Сортирую для красоты
                .forEach(entry -> System.out.printf("Физический кадр %d (занят виртуальной страницей %d)\n",
                        entry.physicalPageNumber(), entry.virtualPageNumber()));
    }

    public void displayPageTable() {
        if (pageTable.isEmpty()) {
            System.out.println("Память не инициализирована. Таблица страниц пуста.");
            return;
        }
        System.out.println("\n--- Таблица страниц ---");
        System.out.println("Номер вирт. стр. | Бит присутствия | Номер физ. стр.");
        System.out.println("-----------------------------------------------------");
        for (PageTableEntry entry : pageTable) {
            String physPage = entry.presenceBit() == 1 ? String.valueOf(entry.physicalPageNumber()) : "N/A";
            System.out.printf("%-18d | %-16d | %-15s\n",
                    entry.virtualPageNumber(), entry.presenceBit(), physPage);
        }
    }

    // Геттер, который понадобится в Main для передачи в MMU.
    public int getOffsetBits() {
        return offsetBits;
    }

    public boolean isInitialized() {
        return !pageTable.isEmpty();
    }
}