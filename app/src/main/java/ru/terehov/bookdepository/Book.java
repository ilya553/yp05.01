package ru.terehov.bookdepository;

import java.util.Date;
import java.util.UUID;

public class Book {

    private UUID mId;
    private String mTitle;
    private Date mDate;
    private boolean mReaded;

    // ========== САМОСТОЯТЕЛЬНОЕ ЗАДАНИЕ 2: Поле для хранения URI обложки ==========
    private String mCoverUri;

    public Book() {
        this(UUID.randomUUID());
    }

    // НОВЫЙ КОНСТРУКТОР ДЛЯ ВОССТАНОВЛЕНИЯ ИЗ БД
    public Book(UUID id) {
        mId = id;
        mDate = new Date();
        mTitle = "";
        mCoverUri = null;  // Изначально обложка не выбрана
    }

    public UUID getId() {
        return mId;
    }

    public String getTitle() {
        return mTitle;
    }

    public void setTitle(String title) {
        mTitle = title;
    }

    public Date getDate() {
        return mDate;
    }

    public void setDate(Date date) {
        mDate = date;
    }

    public boolean isReaded() {
        return mReaded;
    }

    public void setReaded(boolean readed) {
        mReaded = readed;
    }

    // ========== САМОСТОЯТЕЛЬНОЕ ЗАДАНИЕ 2: Геттер и сеттер для обложки ==========
    public String getCoverUri() {
        return mCoverUri;
    }

    public void setCoverUri(String coverUri) {
        mCoverUri = coverUri;
    }

    public boolean hasCover() {
        return mCoverUri != null && !mCoverUri.isEmpty();
    }
}