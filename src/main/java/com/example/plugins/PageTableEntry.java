package com.example.plugins;

// Файл: PageTableEntry.java
// Я создаю этот 'record', чтобы удобно хранить одну запись из моей таблицы страниц.
// Он будет содержать номер виртуальной страницы, бит присутствия и номер физической страницы.
// Использование record избавляет меня от необходимости писать конструкторы, геттеры, equals и hashCode вручную.
public record PageTableEntry(int virtualPageNumber, int presenceBit, int physicalPageNumber) {
}