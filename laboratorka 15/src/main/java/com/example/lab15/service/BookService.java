package com.example.lab15.service;

import com.example.lab15.model.Book;
import com.example.lab15.repository.BookRepository;
import java.time.Year;
import java.util.*;
import java.util.stream.Collectors;

public class BookService {
    private final BookRepository repository;
    private final List<Book> books;

    public BookService(BookRepository repository) {
        this.repository = repository;
        this.books = new ArrayList<>(repository.loadAll());
    }

    public List<Book> getAllBooks() {
        return new ArrayList<>(books);
    }

    public List<Book> filterBooks(String query, String genreFilter) {
        String q = query == null ? "" : query.trim().toLowerCase();
        return books.stream()
                .filter(b -> q.isEmpty() ||
                        b.getTitle().toLowerCase().contains(q) ||
                        b.getAuthor().toLowerCase().contains(q))
                .filter(b -> genreFilter == null || genreFilter.equals("Все жанры") ||
                        b.getGenre().equalsIgnoreCase(genreFilter))
                .collect(Collectors.toList());
    }

    public void addBook(String title, String author, String yearStr, String genre, boolean available) {
        validate(title, author, yearStr, genre);
        int year = Integer.parseInt(yearStr.trim());
        Book book = new Book(UUID.randomUUID().toString(), title.trim(), author.trim(), year, genre.trim(), available);
        books.add(book);
        repository.saveAll(books);
    }

    public void updateBook(Book book, String title, String author, String yearStr, String genre, boolean available) {
        validate(title, author, yearStr, genre);
        book.setTitle(title.trim());
        book.setAuthor(author.trim());
        book.setYear(Integer.parseInt(yearStr.trim()));
        book.setGenre(genre.trim());
        book.setAvailable(available);
        repository.saveAll(books);
    }

    public void deleteBook(Book book) {
        books.remove(book);
        repository.saveAll(books);
    }

    private void validate(String title, String author, String yearStr, String genre) {
        if (title == null || title.isBlank()) throw new IllegalArgumentException("Введите название книги.");
        if (author == null || author.isBlank()) throw new IllegalArgumentException("Введите автора книги.");
        if (genre == null || genre.isBlank()) throw new IllegalArgumentException("Укажите жанр.");
        try {
            int year = Integer.parseInt(yearStr.trim());
            int currentYear = Year.now().getValue();
            if (year < 1000 || year > currentYear) {
                throw new IllegalArgumentException("Год издания должен быть от 1000 до " + currentYear + ".");
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Год издания должен быть целым числом.");
        }
    }
}
