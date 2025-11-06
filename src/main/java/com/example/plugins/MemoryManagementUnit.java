package com.example.plugins;

// Файл: MemoryManagementUnit.java
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Это мой модуль Memory Management Unit (MMU).
// Я реализую его как отдельный класс, чтобы имитировать требование о ".DLL".
// Его единственная задача - получить на вход виртуальный адрес и выдать физический.
// Он будет напрямую обращаться к файлу page_table.txt.
public class MemoryManagementUnit {

    private static final String PAGE_TABLE_FILE = "page_table.txt";

    // Главный и единственный публичный метод этого модуля.
    public String translateVirtualToPhysical(String virtualAddressBinary) throws PageFaultException, IOException {
        // Сначала я проверяю входные данные на корректность.
        if (virtualAddressBinary == null || virtualAddressBinary.length() != 16 || !virtualAddressBinary.matches("[01]+")) {
            throw new IllegalArgumentException("Ошибка: Виртуальный адрес должен быть 16-битной двоичной строкой.");
        }

        // Загружаю таблицу страниц из файла.
        // Я использую Map для быстрого поиска по номеру виртуальной страницы.
        Map<Integer, PageTableEntry> pageTable = loadPageTable();

        // Мне нужно знать, сколько бит отведено под смещение. Я читаю это из файла.
        int offsetBits = loadOffsetBits();

        // Разделяю виртуальный адрес на номер страницы и смещение.
        int pageNumberBits = 16 - offsetBits;
        String vpnBinary = virtualAddressBinary.substring(0, pageNumberBits);
        String offsetBinary = virtualAddressBinary.substring(pageNumberBits);

        // Конвертирую двоичный номер страницы в десятичное число.
        int vpnDecimal = Integer.parseInt(vpnBinary, 2);

        // Ищу запись для этой страницы в моей загруженной таблице.
        PageTableEntry entry = pageTable.get(vpnDecimal);

        if (entry == null || entry.presenceBit() == 0) {
            // Если записи нет или бит присутствия равен 0, это Page Fault!
            // "Выбрасываю" исключение.
            throw new PageFaultException("Ошибка отсутствия страницы (Page Fault) для виртуальной страницы " + vpnDecimal);
        }

        // Если все в порядке, получаю номер физического кадра.
        int pfnDecimal = entry.physicalPageNumber();

        // Конвертирую номер физического кадра в двоичную строку.
        String pfnBinary = Integer.toBinaryString(pfnDecimal);

        // Мне нужно дополнить двоичный номер нулями слева, чтобы его длина соответствовала количеству бит.
        while (pfnBinary.length() < pageNumberBits) {
            pfnBinary = "0" + pfnBinary;
        }

        // Собираю итоговый физический адрес, соединяя номер физического кадра и смещение.
        return pfnBinary + offsetBinary;
    }

    // Вспомогательный метод для загрузки таблицы из файла в Map.
    private Map<Integer, PageTableEntry> loadPageTable() throws IOException {
        Map<Integer, PageTableEntry> table = new HashMap<>();
        List<String> lines = Files.readAllLines(Paths.get(PAGE_TABLE_FILE));

        // Пропускаю первые две строки (метаданные и заголовок).
        for (int i = 2; i < lines.size(); i++) {
            String[] parts = lines.get(i).split(",");
            int vpn = Integer.parseInt(parts[0]);
            int present = Integer.parseInt(parts[1]);
            int pfn = Integer.parseInt(parts[2]);
            table.put(vpn, new PageTableEntry(vpn, present, pfn));
        }
        return table;
    }

    // Вспомогательный метод, чтобы прочитать только количество бит смещения из файла.
    private int loadOffsetBits() throws IOException {
        List<String> lines = Files.readAllLines(Paths.get(PAGE_TABLE_FILE));
        if (lines.isEmpty() || !lines.get(0).startsWith("PageSizeBits:")) {
            throw new IOException("Файл таблицы страниц поврежден или не содержит метаданных о размере страницы.");
        }
        return Integer.parseInt(lines.get(0).split(":")[1]);
    }
}