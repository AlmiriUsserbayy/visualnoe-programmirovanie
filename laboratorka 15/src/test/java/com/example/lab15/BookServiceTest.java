package com.example.lab15;

import com.example.lab15.repository.BookRepository;
import com.example.lab15.service.BookService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BookServiceTest {
    @Test
    void testValidationRejectsInvalidYear() {
        BookService service = new BookService(new BookRepository());
        assertThrows(IllegalArgumentException.class, () ->
                service.addBook("Тест", "Автор", "999", "Жанр", true)
        );
    }

    @Test
    void testFilterByTitle() {
        BookService service = new BookService(new BookRepository());
        assertFalse(service.filterBooks("Мастер", "Все жанры").isEmpty());
    }
}
