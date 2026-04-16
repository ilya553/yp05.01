package ru.terehov.bookdepository;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.format.DateFormat;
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
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import java.io.File;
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
    private static final int REQUEST_PICK_IMAGE = 2;

    // Константы для камеры
    private static final int REQUEST_PHOTO = 3;
    private static final int REQUEST_CAMERA_PERMISSION = 100;

    private Book mBook;
    private EditText mTitleField;
    private TextView mDateTextView;
    private CheckBox mReadedCheckBox;
    private Button mDateButton;
    private Button mTimeButton;
    private Button mReportButton;
    private Button mSearchWebButton;

    // Компоненты для галереи
    private ImageView mCoverImageView;
    private Button mPickCoverButton;
    private Button mReportWithCoverButton;
    private Uri mSelectedImageUri;

    // Компоненты для камеры
    private ImageView mPhotoButton;   // в макете это ImageView
    private ImageView mPhotoView;     // превью фото с камеры
    private File mPhotoFile;          // файл для сохранения снимка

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

        // Восстанавливаем URI обложки (галерея)
        if (mBook.getCoverUri() != null && !mBook.getCoverUri().isEmpty()) {
            mSelectedImageUri = Uri.parse(mBook.getCoverUri());
        }

        // Получаем файл для фото с камеры
        mPhotoFile = BookLab.get(getActivity()).getPhotoFile(mBook);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        Log.d(TAG, "onCreateView() вызван");
        View view = inflater.inflate(R.layout.fragment_book, container, false);

        // Инициализация полей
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

        // Компоненты галереи
        mCoverImageView = view.findViewById(R.id.book_cover_image);
        mPickCoverButton = view.findViewById(R.id.book_pick_cover);
        mReportWithCoverButton = view.findViewById(R.id.book_report_with_cover);

        if (mSelectedImageUri != null) {
            mCoverImageView.setImageURI(mSelectedImageUri);
        }

        mPickCoverButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openGallery();
            }
        });

        mReportWithCoverButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendReportWithCover();
            }
        });

        mReportButton = view.findViewById(R.id.book_report);
        mReportButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_SEND);
                intent.setType("text/plain");
                intent.putExtra(Intent.EXTRA_TEXT, getBookReport());
                intent.putExtra(Intent.EXTRA_SUBJECT,
                        getString(R.string.book_report_subject));

                PackageManager packageManager = getActivity().getPackageManager();
                if (intent.resolveActivity(packageManager) != null) {
                    Intent chooserIntent = Intent.createChooser(intent,
                            getString(R.string.send_report));
                    startActivity(chooserIntent);
                } else {
                    Toast.makeText(getActivity(),
                            R.string.no_apps_for_sharing,
                            Toast.LENGTH_SHORT).show();
                }
            }
        });

        mSearchWebButton = view.findViewById(R.id.book_search_web);
        mSearchWebButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String query = mBook.getTitle();
                Uri webPage = Uri.parse("https://www.google.com/search?q=" + Uri.encode(query));
                Intent intent = new Intent(Intent.ACTION_VIEW, webPage);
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

        // ========== ИНИЦИАЛИЗАЦИЯ КАМЕРЫ (ИСПРАВЛЕНО) ==========
        mPhotoButton = view.findViewById(R.id.book_camera);
        mPhotoView = view.findViewById(R.id.book_photo);

        // Проверяем доступность камеры
        PackageManager packageManager = getActivity().getPackageManager();
        Intent checkIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        boolean canTakePhoto = mPhotoFile != null &&
                checkIntent.resolveActivity(packageManager) != null;

        Log.d(TAG, "Камера доступна: " + canTakePhoto);
        if (mPhotoFile != null) {
            Log.d(TAG, "Файл для фото: " + mPhotoFile.getAbsolutePath());
        }

        if (canTakePhoto) {
            mPhotoButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Log.d(TAG, "Клик по кнопке камеры");

                    // Проверка разрешения камеры для Android 6+
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        if (ContextCompat.checkSelfPermission(getActivity(),
                                Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                            Log.d(TAG, "Запрашиваем разрешение камеры");
                            requestCameraPermission();
                            return;
                        }
                    }

                    // Создаём НОВЫЙ интент при каждом клике
                    Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);

                    // Убеждаемся, что директория существует
                    if (mPhotoFile != null && mPhotoFile.getParentFile() != null) {
                        if (!mPhotoFile.getParentFile().exists()) {
                            boolean created = mPhotoFile.getParentFile().mkdirs();
                            Log.d(TAG, "Создание директории: " + created);
                        }
                    }

                    Uri uri;
                    if (Build.VERSION.SDK_INT < 24) {
                        uri = Uri.fromFile(mPhotoFile);
                    } else {
                        String authority = getActivity().getPackageName() + ".fileprovider";
                        uri = FileProvider.getUriForFile(getActivity(), authority, mPhotoFile);
                    }

                    Log.d(TAG, "URI для фото: " + uri.toString());

                    takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, uri);
                    takePictureIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                    takePictureIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

                    try {
                        startActivityForResult(takePictureIntent, REQUEST_PHOTO);
                    } catch (Exception e) {
                        Log.e(TAG, "Ошибка запуска камеры: " + e.getMessage(), e);
                        Toast.makeText(getActivity(),
                                "Ошибка запуска камеры: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                }
            });
        } else {
            mPhotoButton.setEnabled(false);
            mPhotoButton.setAlpha(0.5f);
            Log.d(TAG, "Камера недоступна, кнопка отключена");
        }

        // Открытие диалога с увеличенным фото по клику на превью
        mPhotoView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mPhotoFile != null && mPhotoFile.exists()) {
                    PhotoDetailFragment dialog = PhotoDetailFragment.newInstance(mPhotoFile.getPath());
                    dialog.show(getParentFragmentManager(), "photo_detail");
                }
            }
        });

        // Обновление превью
        updatePhotoView();

        updateDate();
        updateTime();

        return view;
    }

    private void updatePhotoView() {
        if (mPhotoFile == null || !mPhotoFile.exists()) {
            mPhotoView.setImageDrawable(null);
        } else {
            Bitmap bitmap = PictureUtils.getScaledBitmap(mPhotoFile.getPath(), getActivity());
            mPhotoView.setImageBitmap(bitmap);
        }
    }

    private void requestCameraPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            requestPermissions(new String[]{Manifest.permission.CAMERA},
                    REQUEST_CAMERA_PERMISSION);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(getActivity(), "Разрешение получено", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getActivity(),
                        R.string.camera_permission_required,
                        Toast.LENGTH_SHORT).show();
            }
        } else {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        }
    }

    private String getBookReport() {
        String readedString = mBook.isReaded() ?
                getString(R.string.book_report_readed) :
                getString(R.string.book_report_unreaded);
        String dateString = DateFormat.getDateFormat(getActivity()).format(mBook.getDate());
        return getString(R.string.book_report, mBook.getTitle(), dateString, readedString);
    }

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

    private void sendReportWithCover() {
        if (mSelectedImageUri == null) {
            Toast.makeText(getActivity(),
                    R.string.select_cover_first,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_TEXT, getBookReport());
        intent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.book_report_subject));
        intent.putExtra(Intent.EXTRA_STREAM, mSelectedImageUri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        PackageManager pm = getActivity().getPackageManager();
        if (intent.resolveActivity(pm) != null) {
            Intent chooser = Intent.createChooser(intent, getString(R.string.send_cover_chooser));
            startActivity(chooser);
        } else {
            Toast.makeText(getActivity(),
                    R.string.no_apps_for_sharing,
                    Toast.LENGTH_SHORT).show();
        }
    }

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
            mSelectedImageUri = data.getData();
            if (mSelectedImageUri != null) {
                mCoverImageView.setImageURI(mSelectedImageUri);
                mBook.setCoverUri(mSelectedImageUri.toString());
                try {
                    getActivity().getContentResolver().takePersistableUriPermission(
                            mSelectedImageUri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (SecurityException e) {
                    Log.w(TAG, "Не удалось получить постоянное разрешение: " + e.getMessage());
                }
                Log.d(TAG, "Обложка выбрана: " + mSelectedImageUri.toString());
            }
        } else if (requestCode == REQUEST_PHOTO) {
            Log.d(TAG, "Результат от камеры получен");
            if (mPhotoFile != null && mPhotoFile.exists()) {
                Log.d(TAG, "Файл фото существует, размер: " + mPhotoFile.length() + " байт");
            } else {
                Log.d(TAG, "Файл фото НЕ существует!");
            }
            updatePhotoView();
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