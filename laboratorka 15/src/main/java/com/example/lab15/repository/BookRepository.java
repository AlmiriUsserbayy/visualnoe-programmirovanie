package com.example.lab15.repository;

import com.example.lab15.model.Book;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class BookRepository {
    private final Path dataFile;

    public BookRepository() {
        Path dataDir = Path.of(System.getProperty("user.home"), ".library-app");
        try {
            Files.createDirectories(dataDir);
        } catch (IOException e) {
            throw new RuntimeException("Не удалось создать папку данных", e);
        }
        this.dataFile = dataDir.resolve("books.csv");
    }

    public List<Book> loadAll() {
        List<Book> books = new ArrayList<>();
        if (!Files.exists(dataFile)) {
            books.add(new Book(UUID.randomUUID().toString(), "Мастер и Маргарита", "М. Булгаков", 1967, "Роман", true));
            books.add(new Book(UUID.randomUUID().toString(), "Чистый код", "Р. Мартин", 2008, "Программирование", true));
            books.add(new Book(UUID.randomUUID().toString(), "1984", "Дж. Оруэлл", 1949, "Антиутопия", false));
            saveAll(books);
            return books;
        }
        try {
            List<String> lines = Files.readAllLines(dataFile, StandardCharsets.UTF_8);
            for (String line : lines) {
                if (line.isBlank()) continue;
                String[] parts = line.split(";", -1);
                if (parts.length == 6) {
                    books.add(new Book(
                            parts[0],
                            parts[1],
                            parts[2],
                            Integer.parseInt(parts[3]),
                            parts[4],
                            Boolean.parseBoolean(parts[5])
                    ));
                }
            }
        } catch (IOException | NumberFormatException e) {
            e.printStackTrace();
        }
        return books;
    }

    public void saveAll(List<Book> books) {
        List<String> lines = new ArrayList<>();
        for (Book b : books) {
            lines.add(String.join(";",
                    b.getId(),
                    b.getTitle().replace(";", ","),
                    b.getAuthor().replace(";", ","),
                    String.valueOf(b.getYear()),
                    b.getGenre().replace(";", ","),
                    String.valueOf(b.isAvailable())
            ));
        }
        try {
            Files.write(dataFile, lines, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Ошибка сохранения данных в файл", e);
        }
    }
}
