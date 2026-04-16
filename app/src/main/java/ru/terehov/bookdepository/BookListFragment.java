package ru.terehov.bookdepository;

import android.content.Intent;
import android.content.pm.PackageManager;  // ЗАДАНИЕ 3: импорт для проверки
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;                // ЗАДАНИЕ 3: импорт для Toast

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class BookListFragment extends Fragment {
    private RecyclerView mBookRecyclerView;
    private BookAdapter mAdapter;
    private boolean mSubtitleVisible = false;
    private View mEmptyView;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_book_list, container, false);
        mBookRecyclerView = view.findViewById(R.id.book_recycler_view);
        mBookRecyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));
        mEmptyView = view.findViewById(R.id.empty_view);
        updateUI();
        return view;
    }

    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
        super.onCreateOptionsMenu(menu, inflater);
        inflater.inflate(R.menu.fragment_book_list, menu);

        MenuItem subtitleItem = menu.findItem(R.id.menu_item_show_subtitle);
        if (subtitleItem != null) {
            if (mSubtitleVisible) {
                subtitleItem.setTitle(R.string.hide_subtitle);
            } else {
                subtitleItem.setTitle(R.string.show_subtitle);
            }
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.menu_item_new_book) {
            Book book = new Book();
            BookLab.get(getActivity()).addBook(book);
            Intent intent = BookPagerActivity.newIntent(getActivity(), book.getId());
            startActivity(intent);
            return true;
        } else if (itemId == R.id.menu_item_show_subtitle) {
            mSubtitleVisible = !mSubtitleVisible;
            requireActivity().invalidateOptionsMenu();
            updateSubtitle();
            return true;
        } else if (itemId == R.id.menu_item_share_list) {
            // ========== ЗАДАНИЕ 3: Обработка нажатия "Поделиться списком" ==========
            shareBookList();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ========== ЗАДАНИЕ 3: Метод для отправки списка книг ==========
    /**
     * Формирует список всех книг и отправляет его через неявный интент ACTION_SEND.
     * Список содержит названия книг и их статус прочтения.
     */
    private void shareBookList() {
        List<Book> books = BookLab.get(getActivity()).getBooks();

        // Проверяем, есть ли книги
        if (books == null || books.isEmpty()) {
            Toast.makeText(getActivity(),
                    R.string.book_list_empty,
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Формируем текст списка
        StringBuilder listBuilder = new StringBuilder();

        for (Book book : books) {
            String status = book.isReaded() ?
                    getString(R.string.status_read) :
                    getString(R.string.status_unread);

            String bookLine = getString(R.string.share_list_item_format,
                    book.getTitle(),
                    status);
            listBuilder.append(bookLine);
        }

        // Формируем итоговое сообщение
        String fullMessage = getString(R.string.share_list_format, listBuilder.toString());

        // Создаём неявный интент ACTION_SEND
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, fullMessage);
        intent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_list_subject));

        // Проверяем, есть ли приложения для обработки
        PackageManager pm = getActivity().getPackageManager();
        if (intent.resolveActivity(pm) != null) {
            Intent chooserIntent = Intent.createChooser(intent,
                    getString(R.string.share_list_chooser));
            startActivity(chooserIntent);
        } else {
            Toast.makeText(getActivity(),
                    R.string.no_apps_for_sharing,
                    Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        updateUI();
    }

    // ШАГ 9: ОБНОВЛЁННЫЙ МЕТОД updateUI()
    private void updateUI() {
        BookLab bookLab = BookLab.get(getActivity());
        List<Book> books = bookLab.getBooks();

        if (mEmptyView == null) return;

        if (books.isEmpty()) {
            mBookRecyclerView.setVisibility(View.GONE);
            mEmptyView.setVisibility(View.VISIBLE);
        } else {
            mBookRecyclerView.setVisibility(View.VISIBLE);
            mEmptyView.setVisibility(View.GONE);

            if (mAdapter == null) {
                mAdapter = new BookAdapter(books);
                mBookRecyclerView.setAdapter(mAdapter);
            } else {
                // ВАЖНОЕ ИЗМЕНЕНИЕ: обновляем данные через setBooks
                mAdapter.setBooks(books);
            }
        }
        updateSubtitle();
    }

    private void updateSubtitle() {
        if (getActivity() == null) return;
        int bookCount = BookLab.get(getActivity()).getBooks().size();
        String subtitle = getResources().getQuantityString(R.plurals.subtitle_plural, bookCount, bookCount);
        if (!mSubtitleVisible) {
            subtitle = null;
        }
        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity.getSupportActionBar() != null) {
            activity.getSupportActionBar().setSubtitle(subtitle);
        }
    }

    // ===== ВНУТРЕННИЙ КЛАСС BookHolder =====
    private class BookHolder extends RecyclerView.ViewHolder implements View.OnClickListener {
        private Book mBook;
        private TextView mTitleTextView;
        private TextView mDateTextView;
        private CheckBox mReadedCheckBox;

        public BookHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_book, parent, false));
            mTitleTextView = itemView.findViewById(R.id.list_item_book_title_text_view);
            mDateTextView = itemView.findViewById(R.id.list_item_book_date_text_view);
            mReadedCheckBox = itemView.findViewById(R.id.list_item_book_readed_check_box);
            itemView.setOnClickListener(this);
        }

        public void bind(Book book) {
            mBook = book;
            mTitleTextView.setText(mBook.getTitle());
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
            mDateTextView.setText(sdf.format(mBook.getDate()));
            mReadedCheckBox.setChecked(mBook.isReaded());
        }

        @Override
        public void onClick(View v) {
            Intent intent = BookPagerActivity.newIntent(getActivity(), mBook.getId());
            startActivity(intent);
        }
    }

    // ===== ВНУТРЕННИЙ КЛАСС BookAdapter =====
    private class BookAdapter extends RecyclerView.Adapter<BookHolder> {
        private List<Book> mBooks;

        public BookAdapter(List<Book> books) {
            mBooks = books;
        }

        // ШАГ 8: МЕТОД ДЛЯ ОБНОВЛЕНИЯ СПИСКА
        public void setBooks(List<Book> books) {
            mBooks = books;
            notifyDataSetChanged();
        }

        @Override
        public BookHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater inflater = LayoutInflater.from(getActivity());
            return new BookHolder(inflater, parent);
        }

        @Override
        public void onBindViewHolder(BookHolder holder, int position) {
            Book book = mBooks.get(position);
            holder.bind(book);
        }

        @Override
        public int getItemCount() {
            return mBooks.size();
        }
    }
}