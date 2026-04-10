package ru.terehov.bookdepository;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class BookFragment extends Fragment {

    private static final String TAG = "BookFragment";
    private static final String ARG_BOOK_ID = "book_id";
    private static final String DIALOG_DATE = "DialogDate";
    private static final int REQUEST_DATE = 0;

    // ========== ДОПОЛНИТЕЛЬНОЕ ЗАДАНИЕ 1: константы для TimePicker ==========
    private static final String DIALOG_TIME = "DialogTime";
    private static final int REQUEST_TIME = 1;

    private Book mBook;
    private EditText mTitleField;
    private TextView mDateTextView;
    private CheckBox mReadedCheckBox;
    private Button mDateButton;

    // ========== ДОПОЛНИТЕЛЬНОЕ ЗАДАНИЕ 1: кнопка для времени ==========
    private Button mTimeButton;

    public static BookFragment newInstance(UUID bookId) {
        Bundle args = new Bundle();
        args.putSerializable(ARG_BOOK_ID, bookId);
        BookFragment fragment = new BookFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        Log.d(TAG, "onAttach() вызван");
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate() вызван");

        UUID bookId = (UUID) getArguments().getSerializable(ARG_BOOK_ID);
        mBook = BookLab.get(getActivity()).getBook(bookId);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        Log.d(TAG, "onCreateView() вызван");
        View view = inflater.inflate(R.layout.fragment_book, container, false);

        // Поле "Название книги"
        mTitleField = view.findViewById(R.id.book_title);
        mTitleField.setText(mBook.getTitle());
        mTitleField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                mBook.setTitle(s.toString());
                Log.d(TAG, "Название книги: " + mBook.getTitle());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        mDateTextView = view.findViewById(R.id.book_date);
        if (mDateTextView != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
            mDateTextView.setText(sdf.format(mBook.getDate()));
        }

        mReadedCheckBox = view.findViewById(R.id.book_readed);
        mReadedCheckBox.setChecked(mBook.isReaded());
        mReadedCheckBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                mBook.setReaded(isChecked);
                Log.d(TAG, "Статус прочтения: " + isChecked);
            }
        });

        // ========== ЗАМЕНА: использование DatePickerFullFragment вместо DatePickerFragment ==========
        mDateButton = view.findViewById(R.id.book_date_button);
        mDateButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FragmentManager manager = getParentFragmentManager();
                // Вместо DatePickerFragment используем DatePickerFullFragment
                DatePickerFullFragment dialog = DatePickerFullFragment.newInstance(mBook.getDate());
                dialog.setTargetFragment(BookFragment.this, REQUEST_DATE);
                dialog.show(manager, DIALOG_DATE);
            }
        });

        // ========== ДОПОЛНИТЕЛЬНОЕ ЗАДАНИЕ 1: настройка кнопки выбора времени ==========
        mTimeButton = view.findViewById(R.id.book_time_button);
        mTimeButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FragmentManager manager = getParentFragmentManager();
                TimePickerFragment dialog = TimePickerFragment.newInstance(mBook.getDate());
                dialog.setTargetFragment(BookFragment.this, REQUEST_TIME);
                dialog.show(manager, DIALOG_TIME);
            }
        });

        // ШАГ 13 + обновление времени
        updateDate();
        updateTime();

        return view;
    }

    // ========== ШАГ 13: метод для обновления отображения даты ==========
    private void updateDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
        String formattedDate = sdf.format(mBook.getDate());
        if (mDateTextView != null) {
            mDateTextView.setText(formattedDate);
        }
        if (mDateButton != null) {
            mDateButton.setText(formattedDate);
        }
    }

    // ========== ДОПОЛНИТЕЛЬНОЕ ЗАДАНИЕ 1: метод для обновления времени ==========
    private void updateTime() {
        SimpleDateFormat sdfTime = new SimpleDateFormat("HH:mm", Locale.getDefault());
        String formattedTime = sdfTime.format(mBook.getDate());
        if (mTimeButton != null) {
            mTimeButton.setText(formattedTime);
        }
    }

    // ========== ШАГ 12 + ДОПОЛНИТЕЛЬНОЕ ЗАДАНИЕ 1: обработка результатов ==========
    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (resultCode != Activity.RESULT_OK) return;

        if (requestCode == REQUEST_DATE) {
            // Получаем результат от DatePickerFullFragment
            Date date = (Date) data.getSerializableExtra(DatePickerFullFragment.EXTRA_DATE);
            mBook.setDate(date);
            updateDate();
        }
        // ========== Обработка результата от TimePickerFragment ==========
        else if (requestCode == REQUEST_TIME) {
            Date time = (Date) data.getSerializableExtra(TimePickerFragment.EXTRA_TIME);
            // Объединяем новое время с существующей датой
            Calendar existingCal = Calendar.getInstance();
            existingCal.setTime(mBook.getDate());
            Calendar newTimeCal = Calendar.getInstance();
            newTimeCal.setTime(time);
            existingCal.set(Calendar.HOUR_OF_DAY, newTimeCal.get(Calendar.HOUR_OF_DAY));
            existingCal.set(Calendar.MINUTE, newTimeCal.get(Calendar.MINUTE));
            mBook.setDate(existingCal.getTime());
            updateDate();   // обновит дату (если нужно отобразить и дату и время)
            updateTime();   // обновит кнопку времени
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "onViewCreated() вызван");
    }

    @Override
    public void onStart() {
        super.onStart();
        Log.d(TAG, "onStart() вызван");
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume() вызван");
    }

    @Override
    public void onPause() {
        super.onPause();
        Log.d(TAG, "onPause() вызван");
    }

    @Override
    public void onStop() {
        super.onStop();
        Log.d(TAG, "onStop() вызван");
        if (mBook.getTitle() != null && !mBook.getTitle().isEmpty()) {
            Log.d(TAG, "Сохраненное название: " + mBook.getTitle());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        Log.d(TAG, "onDestroyView() вызван");
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy() вызван");
    }

    @Override
    public void onDetach() {
        super.onDetach();
        Log.d(TAG, "onDetach() вызван");
    }
}