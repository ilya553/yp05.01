package ru.terehov.bookdepository;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;  // ШАГ 6: импорт для проверки безопасности
import android.net.Uri;                     // САМ. ЗАДАНИЕ 1: импорт для URI
import android.os.Bundle;
import android.provider.MediaStore;         // ЗАДАНИЕ 2: импорт для MediaStore
import android.text.Editable;
import android.text.TextWatcher;
import android.text.format.DateFormat;      // ШАГ 4: импорт для форматирования даты
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;             // ЗАДАНИЕ 2: импорт для ImageView
import android.widget.TextView;
import android.widget.Toast;                // ШАГ 6: импорт для Toast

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
    private static final String DIALOG_TIME = "DialogTime";
    private static final int REQUEST_TIME = 1;

    // ========== ЗАДАНИЕ 2: Константа для выбора изображения ==========
    private static final int REQUEST_PICK_IMAGE = 2;

    private Book mBook;
    private EditText mTitleField;
    private TextView mDateTextView;
    private CheckBox mReadedCheckBox;
    private Button mDateButton;
    private Button mTimeButton;

    // ШАГ 5: объявление поля для кнопки отправки отчёта
    private Button mReportButton;

    // САМОСТОЯТЕЛЬНОЕ ЗАДАНИЕ 1: объявление поля для кнопки поиска
    private Button mSearchWebButton;

    // ========== ЗАДАНИЕ 2: Компоненты для работы с обложкой ==========
    private ImageView mCoverImageView;
    private Button mPickCoverButton;
    private Button mReportWithCoverButton;
    private Uri mSelectedImageUri;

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
        setHasOptionsMenu(true);

        UUID bookId = (UUID) getArguments().getSerializable(ARG_BOOK_ID);
        mBook = BookLab.get(getActivity()).getBook(bookId);

        // ========== ЗАДАНИЕ 2: Восстанавливаем URI обложки ==========
        if (mBook.getCoverUri() != null && !mBook.getCoverUri().isEmpty()) {
            mSelectedImageUri = Uri.parse(mBook.getCoverUri());
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        Log.d(TAG, "onCreateView() вызван");
        View view = inflater.inflate(R.layout.fragment_book, container, false);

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

        mDateButton = view.findViewById(R.id.book_date_button);
        mDateButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FragmentManager manager = getParentFragmentManager();
                DatePickerFullFragment dialog = DatePickerFullFragment.newInstance(mBook.getDate());
                dialog.setTargetFragment(BookFragment.this, REQUEST_DATE);
                dialog.show(manager, DIALOG_DATE);
            }
        });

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

        // ========== ЗАДАНИЕ 2: Инициализация компонентов для обложки ==========
        mCoverImageView = view.findViewById(R.id.book_cover_image);
        mPickCoverButton = view.findViewById(R.id.book_pick_cover);
        mReportWithCoverButton = view.findViewById(R.id.book_report_with_cover);

        // Отображаем сохранённую обложку, если она есть
        if (mSelectedImageUri != null) {
            mCoverImageView.setImageURI(mSelectedImageUri);
        }

        // Обработчик нажатия на кнопку выбора обложки
        mPickCoverButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openGallery();
            }
        });

        // Обработчик нажатия на кнопку отправки отчёта с обложкой
        mReportWithCoverButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendReportWithCover();
            }
        });

        // ========== ШАГ 5: Инициализация кнопки отправки отчёта и создание неявного интента ==========
        mReportButton = view.findViewById(R.id.book_report);
        mReportButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Создаём неявный интент с действием ACTION_SEND
                Intent intent = new Intent(Intent.ACTION_SEND);
                intent.setType("text/plain");  // Указываем MIME-тип данных
                intent.putExtra(Intent.EXTRA_TEXT, getBookReport());  // Текст отчёта
                intent.putExtra(Intent.EXTRA_SUBJECT,
                        getString(R.string.book_report_subject));  // Тема сообщения

                // ========== ШАГ 6: Проверка безопасности с resolveActivity() ==========
                PackageManager packageManager = getActivity().getPackageManager();
                if (intent.resolveActivity(packageManager) != null) {
                    // Создаём диалог выбора приложения с заголовком
                    Intent chooserIntent = Intent.createChooser(intent,
                            getString(R.string.send_report));
                    startActivity(chooserIntent);
                } else {
                    // Сообщаем пользователю, что нет подходящих приложений
                    Toast.makeText(getActivity(),
                            R.string.no_apps_for_sharing,
                            Toast.LENGTH_SHORT).show();
                }
            }
        });

        // ========== САМОСТОЯТЕЛЬНОЕ ЗАДАНИЕ 1: Кнопка "Найти книгу в Интернете" ==========
        mSearchWebButton = view.findViewById(R.id.book_search_web);
        mSearchWebButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Формируем поисковый запрос с названием книги
                String query = mBook.getTitle();
                // Uri.encode() кодирует специальные символы для URL
                Uri webPage = Uri.parse("https://www.google.com/search?q=" + Uri.encode(query));

                // Создаём неявный интент с действием ACTION_VIEW
                Intent intent = new Intent(Intent.ACTION_VIEW, webPage);

                // Проверяем, есть ли приложение для обработки интента
                PackageManager pm = getActivity().getPackageManager();
                if (intent.resolveActivity(pm) != null) {
                    startActivity(intent);
                } else {
                    Toast.makeText(getActivity(),
                            R.string.no_browser,
                            Toast.LENGTH_SHORT).show();
                }
            }
        });

        updateDate();
        updateTime();

        return view;
    }

    // ========== ШАГ 4: Метод формирования текста отчёта с форматной строкой ==========
    /**
     * Формирует текст отчёта о книге с использованием форматной строки.
     * Используются заполнители:
     *   %1$s - название книги
     *   %2$s - дата добавления
     *   %3$s - статус прочтения
     *
     * @return строка отчёта для отправки
     */
    private String getBookReport() {
        // Определяем строку статуса прочтения в зависимости от состояния чекбокса
        String readedString;
        if (mBook.isReaded()) {
            readedString = getString(R.string.book_report_readed);  // "Книга прочитана"
        } else {
            readedString = getString(R.string.book_report_unreaded);  // "Книга не прочитана"
        }

        // Форматируем дату в удобочитаемый вид (используем android.text.format.DateFormat)
        String dateString = DateFormat.getDateFormat(getActivity()).format(mBook.getDate());

        // Формируем итоговый отчёт, подставляя значения в форматную строку
        // Порядок подстановки: 1 - название, 2 - дата, 3 - статус
        String report = getString(R.string.book_report,
                mBook.getTitle(),      // %1$s
                dateString,            // %2$s
                readedString);         // %3$s

        return report;
    }

    // ========== ЗАДАНИЕ 2: Метод открытия галереи для выбора изображения ==========
    /**
     * Открывает системную галерею для выбора изображения.
     * Используется неявный интент ACTION_PICK с типом image/*
     */
    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");

        PackageManager pm = getActivity().getPackageManager();
        if (intent.resolveActivity(pm) != null) {
            startActivityForResult(intent, REQUEST_PICK_IMAGE);
        } else {
            Toast.makeText(getActivity(),
                    R.string.no_gallery_app,
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ========== ЗАДАНИЕ 2: Метод отправки отчёта с обложкой ==========
    /**
     * Отправляет текстовый отчёт вместе с выбранным изображением обложки.
     * Использует неявный интент ACTION_SEND с типом image/*
     * и дополнительным параметром EXTRA_STREAM для передачи изображения.
     */
    private void sendReportWithCover() {
        // Проверяем, выбрана ли обложка
        if (mSelectedImageUri == null) {
            Toast.makeText(getActivity(),
                    R.string.select_cover_first,
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("image/*");  // Тип данных - изображение
        intent.putExtra(Intent.EXTRA_TEXT, getBookReport());  // Текст отчёта
        intent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.book_report_subject));
        intent.putExtra(Intent.EXTRA_STREAM, mSelectedImageUri);  // URI изображения

        // Даём временное разрешение на чтение URI для принимающего приложения
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        PackageManager packageManager = getActivity().getPackageManager();
        if (intent.resolveActivity(packageManager) != null) {
            Intent chooserIntent = Intent.createChooser(intent,
                    getString(R.string.send_cover_chooser));
            startActivity(chooserIntent);
        } else {
            Toast.makeText(getActivity(),
                    R.string.no_apps_for_sharing,
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ==================== МЕТОДЫ МЕНЮ ====================
    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        super.onCreateOptionsMenu(menu, inflater);
        inflater.inflate(R.menu.fragment_book, menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.menu_item_delete_book) {
            BookLab.get(getActivity()).deleteBook(mBook);
            getActivity().finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ==================== МЕТОДЫ ОБНОВЛЕНИЯ ДАТЫ/ВРЕМЕНИ ====================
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

    private void updateTime() {
        SimpleDateFormat sdfTime = new SimpleDateFormat("HH:mm", Locale.getDefault());
        String formattedTime = sdfTime.format(mBook.getDate());
        if (mTimeButton != null) {
            mTimeButton.setText(formattedTime);
        }
    }

    // ==================== ОБРАБОТКА РЕЗУЛЬТАТОВ ОТ ДИАЛОГОВ ====================
    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (resultCode != Activity.RESULT_OK) return;

        if (requestCode == REQUEST_DATE) {
            Date date = (Date) data.getSerializableExtra(DatePickerFullFragment.EXTRA_DATE);
            mBook.setDate(date);
            updateDate();
        } else if (requestCode == REQUEST_TIME) {
            Date time = (Date) data.getSerializableExtra(TimePickerFragment.EXTRA_TIME);
            Calendar existingCal = Calendar.getInstance();
            existingCal.setTime(mBook.getDate());
            Calendar newTimeCal = Calendar.getInstance();
            newTimeCal.setTime(time);
            existingCal.set(Calendar.HOUR_OF_DAY, newTimeCal.get(Calendar.HOUR_OF_DAY));
            existingCal.set(Calendar.MINUTE, newTimeCal.get(Calendar.MINUTE));
            mBook.setDate(existingCal.getTime());
            updateDate();
            updateTime();
        } else if (requestCode == REQUEST_PICK_IMAGE && data != null) {
            // ========== ЗАДАНИЕ 2: Обработка выбранного изображения ==========
            mSelectedImageUri = data.getData();

            if (mSelectedImageUri != null) {
                // Отображаем выбранное изображение в ImageView
                mCoverImageView.setImageURI(mSelectedImageUri);

                // Сохраняем URI в модель книги для последующего использования
                mBook.setCoverUri(mSelectedImageUri.toString());

                // Запрашиваем постоянное разрешение на доступ к URI
                try {
                    getActivity().getContentResolver().takePersistableUriPermission(
                            mSelectedImageUri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (SecurityException e) {
                    Log.w(TAG, "Не удалось получить постоянное разрешение на URI: " + e.getMessage());
                }

                Log.d(TAG, "Обложка выбрана: " + mSelectedImageUri.toString());
            }
        }
    }

    // ==================== МЕТОДЫ ЖИЗНЕННОГО ЦИКЛА ====================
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
        BookLab.get(getActivity()).updateBook(mBook);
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