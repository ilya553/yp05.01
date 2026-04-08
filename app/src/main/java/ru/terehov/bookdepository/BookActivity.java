package ru.terehov.bookdepository;

import androidx.fragment.app.Fragment;

public class BookActivity extends SingleFragmentActivity {
    @Override
    protected Fragment createFragment() {
        return new BookFragment(); // предполагается, что BookFragment уже существует
    }
}