package com.example.plugins;
// Файл: Main.java
import java.util.Scanner;

// Здесь организую меню для пользователя и буду вызывать методы других классов.
public class Main {

    public static void main(String[] args) {
        // Создаю объекты моих основных классов.
        MemoryManager memoryManager = new MemoryManager();
        MemoryManagementUnit mmu = new MemoryManagementUnit();
        Scanner scanner = new Scanner(System.in);

        // Бесконечный цикл, чтобы меню работало, пока не решу выйти.
        while (true) {
            printMenu();
            System.out.print("Выберите опцию: ");
            String choice = scanner.nextLine();

            // Switch для обработки выбора пользователя.
            switch (choice) {
                case "1":
                    initializeMemory(scanner, memoryManager);
                    break;
                case "2":
                    translateAddress(scanner, mmu, memoryManager);
                    break;
                case "3":
                    memoryManager.displayVirtualAddressSpace();
                    break;
                case "4":
                    memoryManager.displayPhysicalAddressSpace();
                    break;
                case "5":
                    memoryManager.displayOccupiedVirtualAddresses();
                    break;
                case "6":
                    memoryManager.displayOccupiedPhysicalAddresses();
                    break;
                case "7":
                    memoryManager.displayPageTable();
                    break;
                case "0":
                    System.out.println("Завершение работы программы.");
                    return; // Выход из программы
                default:
                    System.out.println("Неверная опция, попробуйте снова.");
            }
            System.out.println("\nНажмите Enter для продолжения...");
            scanner.nextLine(); // Ждем Enter
        }
    }

    // Метод для вывода меню, чтобы не загромождать main.
    private static void printMenu() {
        System.out.println("\n===== Симулятор управления виртуальной памятью =====");
        System.out.println("1. Заполнить/перезаполнить адресные пространства");
        System.out.println("2. Преобразовать виртуальный адрес в физический");
        System.out.println("3. Отобразить виртуальное адресное пространство");
        System.out.println("4. Отобразить физическое адресное пространство");
        System.out.println("5. Отобразить занятые виртуальные адреса");
        System.out.println("6. Отобразить занятые физические адреса");
        System.out.println("7. Отобразить таблицу страниц");
        System.out.println("0. Выход");
    }

    // Метод для опции 1: инициализация памяти.
    private static void initializeMemory(Scanner scanner, MemoryManager memoryManager) {
        try {
            System.out.print("Введите размер страницы (в Кб, например, 4): ");
            int pageSize = Integer.parseInt(scanner.nextLine());

            System.out.print("Введите объем оперативной памяти (в Кб, например, 32): ");
            int ramSize = Integer.parseInt(scanner.nextLine());

            memoryManager.initializeAndFillMemory(pageSize, ramSize);

        } catch (NumberFormatException e) {
            System.err.println("Ошибка: Введено не число. Попробуйте снова.");
        }
    }

    // Метод для опции 2: преобразование адреса.
    private static void translateAddress(Scanner scanner, MemoryManagementUnit mmu, MemoryManager memoryManager) {
        // Проверяю, была ли память вообще инициализирована.
        // Если нет, то файла page_table.txt может не быть, и MMU выдаст ошибку.
        if (!memoryManager.isInitialized()) {
            System.out.println("Ошибка: Сначала необходимо инициализировать память (опция 1).");
            return;
        }

        System.out.println("В каком формате вы хотите ввести адрес?");
        System.out.println("1. Десятичный (например, 20480)");
        System.out.println("2. Шестнадцатеричный (например, 5000)");
        System.out.print("Выберите формат: ");
        String formatChoice = scanner.nextLine();

        String virtualAddressBinary = null;
        int virtualAddressDecimal = -1;

        try {
            switch (formatChoice) {
                case "1":
                    System.out.print("Введите десятичный виртуальный адрес (0-65535): ");
                    String decimalInput = scanner.nextLine();
                    virtualAddressDecimal = Integer.parseInt(decimalInput);
                    break;
                case "2":
                    System.out.print("Введите шестнадцатеричный виртуальный адрес (0-FFFF): ");
                    String hexInput = scanner.nextLine();
                    // Я парсю строку как шестнадцатеричное число.
                    virtualAddressDecimal = Integer.parseInt(hexInput, 16);
                    break;
                default:
                    System.out.println("Неверный выбор формата.");
                    return;
            }

            // Теперь я проверяю, что введенный адрес находится в допустимом диапазоне 16-битной системы.
            if (virtualAddressDecimal < 0 || virtualAddressDecimal > 65535) {
                System.err.println("Ошибка: Адрес выходит за пределы 16-битного пространства (0-65535).");
                return;
            }

            // Преобразую десятичное число в двоичную строку.
            String binaryString = Integer.toBinaryString(virtualAddressDecimal);
            // И дополняю ее нулями слева, чтобы она всегда была длиной 16 бит.
            virtualAddressBinary = String.format("%16s", binaryString).replace(' ', '0');

        } catch (NumberFormatException e) {
            System.err.println("Ошибка: Неверный формат числа. Попробуйте снова.");
            return;
        }

        try {
            // Вызываю "DLL" модуль для преобразования, передавая ему уже подготовленную двоичную строку.
            String physicalAddress = mmu.translateVirtualToPhysical(virtualAddressBinary);

            System.out.println("\n--- Результат преобразования ---");
            System.out.println("Введенный адрес: " + virtualAddressDecimal + " (десятичный)");
            System.out.println("Виртуальный адрес (двоичный): " + virtualAddressBinary);
            System.out.println("Физический адрес (двоичный):   " + physicalAddress);

            // Для наглядности я разделю адрес на номер страницы и смещение.
            int offsetBits = memoryManager.getOffsetBits();
            int pageNumberBits = 16 - offsetBits;

            String vpnBinary = virtualAddressBinary.substring(0, pageNumberBits);
            String offset = virtualAddressBinary.substring(pageNumberBits);
            String pfnBinary = physicalAddress.substring(0, pageNumberBits);

            System.out.println("\nДетализация:");
            System.out.printf("Номер вирт. страницы (VPN): %s (%d)\n", vpnBinary, Integer.parseInt(vpnBinary, 2));
            System.out.printf("Смещение (Offset):          %s (%d)\n", offset, Integer.parseInt(offset, 2));
            System.out.printf("Номер физ. кадра (PFN):   %s (%d)\n", pfnBinary, Integer.parseInt(pfnBinary, 2));
            System.out.printf("Итоговый физ. адрес (дес): %d\n", Integer.parseInt(physicalAddress, 2));


        } catch (PageFaultException e) {
            // Ловлю мою специальную ошибку.
            System.err.println("\n!!! ПРОИЗОШЛА ОШИБКА: " + e.getMessage() + " !!!");
        } catch (Exception e) {
            // Ловлю все остальные возможные ошибки.
            System.err.println("\nПроизошла ошибка при преобразовании: " + e.getMessage());
        }
    }
}