package com.example.plugins;

// Файл: PageFaultException.java
// Я создаю свой собственный класс исключения.
// Это хорошая практика, чтобы я мог точно определить и обработать ошибку отсутствия страницы (Page Fault).
// Он наследуется от стандартного класса Exception.
public class PageFaultException extends Exception {
    public PageFaultException(String message) {
        super(message);
    }
}