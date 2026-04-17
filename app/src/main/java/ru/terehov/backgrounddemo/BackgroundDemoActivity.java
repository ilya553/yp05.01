package ru.terehov.backgrounddemo;

import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;


/**
 * Активность для демонстрации работы с фоновыми задачами в Android
 *
 * Демонстрирует:
 * 1. Использование Handler для таймера
 * 2. Использование AsyncTask для фоновой загрузки
 * 3. Обработку отмены задачи
 * 4. Обработку ошибок
 * 5. Параллельное выполнение нескольких задач
 */
public class BackgroundDemoActivity extends AppCompatActivity {

    // ==================== ПЕРЕМЕННЫЕ ДЛЯ ТАЙМЕРА ====================

    /** TextView для отображения счетчика секунд */
    private TextView mTimerText;

    /** Кнопка запуска таймера */
    private Button mStartTimerButton;

    /** Кнопка остановки таймера */
    private Button mStopTimerButton;

    /**
     * Handler, связанный с главным потоком (UI thread)
     * Используется для отправки Runnable в очередь главного потока
     */
    private Handler mHandler = new Handler(Looper.getMainLooper());

    /** Текущее значение счетчика секунд */
    private int mSeconds = 0;

    /** Флаг, указывающий, работает ли таймер */
    private boolean mTimerRunning = false;

    // ==================== ПЕРЕМЕННЫЕ ДЛЯ ФОНОВОЙ ЗАГРУЗКИ ====================

    /** ProgressBar для отображения прогресса загрузки */
    private ProgressBar mProgressBar;

    /** TextView для отображения процента выполнения */
    private TextView mProgressText;

    /** TextView для отображения результата загрузки или ошибки */
    private TextView mResultText;

    /** Кнопка запуска обычной загрузки */
    private Button mStartLoadingButton;

    /** Кнопка отмены загрузки (доп. задание 1) */
    private Button mCancelLoadingButton;

    /** Кнопка запуска загрузки с возможной ошибкой (доп. задание 2) */
    private Button mErrorLoadingButton;

    /** Текущая выполняемая задача загрузки */
    private LoadingTask mLoadingTask;

    // ==================== ПЕРЕМЕННЫЕ ДЛЯ ПАРАЛЛЕЛЬНЫХ ЗАДАЧ ====================

    /** Массив ProgressBar для параллельных задач */
    private ProgressBar[] mParallelProgressBars = new ProgressBar[3];

    /** Массив TextView для отображения статуса параллельных задач */
    private TextView[] mParallelTexts = new TextView[3];

    /** Кнопка запуска параллельных задач */
    private Button mStartParallelButton;

    /** Кнопка остановки параллельных задач */
    private Button mStopParallelButton;

    /** Список активных параллельных задач */
    private List<ParallelLoadingTask> mParallelTasks = new ArrayList<>();

    /** Флаг работы параллельных задач */
    private boolean mParallelRunning = false;

    // ==================== ЖИЗНЕННЫЙ ЦИКЛ АКТИВНОСТИ ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_background_demo);

        // Инициализация всех компонентов UI
        initTimerUI();
        initLoadingUI();
        initParallelTasksUI();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        // Останавливаем таймер при уничтожении активности
        mTimerRunning = false;

        // Отменяем задачу загрузки, если она выполняется
        if (mLoadingTask != null) {
            mLoadingTask.cancel(true);
        }

        // Останавливаем все параллельные задачи
        stopAllParallelTasks();
    }

    // ==================== ИНИЦИАЛИЗАЦИЯ UI ====================

    /**
     * Инициализация элементов управления таймером
     */
    private void initTimerUI() {
        // Находим все View по их ID
        mTimerText = findViewById(R.id.timer_text);
        mStartTimerButton = findViewById(R.id.start_timer_button);
        mStopTimerButton = findViewById(R.id.stop_timer_button);

        // Устанавливаем обработчики нажатий на кнопки
        mStartTimerButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startTimer();
            }
        });

        mStopTimerButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopTimer();
            }
        });
    }

    /**
     * Инициализация элементов управления фоновой загрузкой
     */
    private void initLoadingUI() {
        mProgressBar = findViewById(R.id.progress_bar);
        mProgressText = findViewById(R.id.progress_text);
        mResultText = findViewById(R.id.result_text);
        mStartLoadingButton = findViewById(R.id.start_loading_button);
        mCancelLoadingButton = findViewById(R.id.cancel_loading_button);
        mErrorLoadingButton = findViewById(R.id.error_loading_button);

        // Обработчик для обычной загрузки (без ошибок)
        mStartLoadingButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startLoading(false); // false - без симуляции ошибки
            }
        });

        // Обработчик для загрузки с возможной ошибкой (доп. задание 2)
        mErrorLoadingButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startLoading(true); // true - с симуляцией ошибки
            }
        });

        // Обработчик для кнопки отмены (доп. задание 1)
        mCancelLoadingButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cancelLoading();
            }
        });
    }

    /**
     * Инициализация элементов для параллельных задач (доп. задание 3)
     */
    private void initParallelTasksUI() {
        // Инициализация ProgressBar'ов
        mParallelProgressBars[0] = findViewById(R.id.parallel_progress_1);
        mParallelProgressBars[1] = findViewById(R.id.parallel_progress_2);
        mParallelProgressBars[2] = findViewById(R.id.parallel_progress_3);

        // Инициализация TextView для статуса
        mParallelTexts[0] = findViewById(R.id.parallel_text_1);
        mParallelTexts[1] = findViewById(R.id.parallel_text_2);
        mParallelTexts[2] = findViewById(R.id.parallel_text_3);

        mStartParallelButton = findViewById(R.id.start_parallel_button);
        mStopParallelButton = findViewById(R.id.stop_parallel_button);

        mStartParallelButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startParallelTasks();
            }
        });

        mStopParallelButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopAllParallelTasks();
            }
        });
    }


    // ==================== ТАЙМЕР С ИСПОЛЬЗОВАНИЕМ HANDLER ====================

    /**
     * Запуск таймера
     * Устанавливает флаг mTimerRunning в true и запускает рекурсивное обновление
     */
    private void startTimer() {
        mTimerRunning = true;
        mSeconds = 0;

        // Блокируем кнопку запуска и разблокируем кнопку остановки
        mStartTimerButton.setEnabled(false);
        mStopTimerButton.setEnabled(true);

        // Запускаем рекурсивное обновление таймера
        runTimer();

        Toast.makeText(this, "Таймер запущен", Toast.LENGTH_SHORT).show();
    }

    /**
     * Рекурсивное обновление таймера с использованием Handler
     *
     * Handler.post() - добавляет Runnable в очередь главного потока
     * Handler.postDelayed() - добавляет Runnable с задержкой
     *
     * ВАЖНО: Этот код выполняется в UI-потоке, поэтому можно безопасно
     * обновлять TextView
     */
    private void runTimer() {
        // Создаем Runnable, который будет обновлять счетчик
        mHandler.post(new Runnable() {
            @Override
            public void run() {
                // Проверяем, должен ли таймер продолжать работу
                if (mTimerRunning) {
                    mSeconds++; // Увеличиваем счетчик
                    mTimerText.setText(mSeconds + " секунд"); // Обновляем UI

                    // Планируем следующий запуск через 1000 мс (1 секунду)
                    // this ссылается на этот же Runnable
                    mHandler.postDelayed(this, 1000);
                }
            }
        });
    }

    /**
     * Остановка таймера
     * Сбрасывает флаг mTimerRunning в false
     */
    private void stopTimer() {
        mTimerRunning = false;

        // Разблокируем кнопку запуска и блокируем кнопку остановки
        mStartTimerButton.setEnabled(true);
        mStopTimerButton.setEnabled(false);

        Toast.makeText(this, "Таймер остановлен на " + mSeconds + " секунде",
                Toast.LENGTH_SHORT).show();
    }

    // ==================== ФОНОВАЯ ЗАГРУЗКА С ASYNCTASK ====================

    /**
     * Запуск фоновой загрузки
     * @param simulateError - если true, будет симуляция случайной ошибки
     */
    private void startLoading(boolean simulateError) {
        // Блокируем кнопки запуска и разблокируем кнопку отмены
        mStartLoadingButton.setEnabled(false);
        mErrorLoadingButton.setEnabled(false);
        mCancelLoadingButton.setEnabled(true);

        // Очищаем предыдущий результат
        mResultText.setText("");

        // Сбрасываем прогресс
        mProgressBar.setProgress(0);
        mProgressText.setText("Прогресс: 0%");

        // Создаем и запускаем новую задачу
        mLoadingTask = new LoadingTask(simulateError);
        mLoadingTask.execute(100); // 100 - количество шагов загрузки
    }

    /**
     * Отмена текущей загрузки (доп. задание 1)
     */
    private void cancelLoading() {
        if (mLoadingTask != null) {
            // Вызываем cancel(true) для прерывания задачи
            // true - разрешает прерывание потока через Thread.interrupt()
            mLoadingTask.cancel(true);
            Toast.makeText(this, "Загрузка отменена", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Внутренний класс для выполнения фоновой загрузки
     *
     * AsyncTask<Params, Progress, Result>
     * - Params: Integer - количество шагов загрузки
     * - Progress: Integer - текущий прогресс (0-100)
     * - Result: String - сообщение о результате
     *
     * ВАЖНО: AsyncTask устарел в API 30, но используется в учебных целях
     * В реальных проектах следует использовать Coroutines или WorkManager
     */
    private class LoadingTask extends AsyncTask<Integer, Integer, String> {

        /** Флаг для симуляции ошибки (доп. задание 2) */
        private boolean mSimulateError;

        /** Генератор случайных чисел для симуляции ошибки */
        private Random mRandom = new Random();

        /**
         * Конструктор задачи
         * @param simulateError - включать ли симуляцию ошибки
         */
        public LoadingTask(boolean simulateError) {
            this.mSimulateError = simulateError;
        }

        /**
         * Выполняется в UI-потоке перед началом фоновой задачи
         * Используется для подготовки UI
         */
        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            mResultText.setText("Начинаем загрузку...");
        }

        /**
         * Выполняется в ФОНОВОМ потоке
         * Здесь выполняется длительная операция
         *
         * ВАЖНО: Нельзя обновлять UI напрямую из этого метода!
         * Для обновления UI используйте publishProgress()
         *
         * @param params - параметры, переданные в execute()
         * @return результат выполнения
         */
        @Override
        protected String doInBackground(Integer... params) {
            int max = params[0]; // Получаем количество шагов

            try {
                // Цикл, эмулирующий процесс загрузки
                for (int i = 1; i <= max; i++) {

                    // ПРОВЕРКА ОТМЕНЫ (доп. задание 1)
                    // isCancelled() возвращает true, если был вызван cancel()
                    if (isCancelled()) {
                        return "Загрузка отменена пользователем";
                    }

                    // Эмуляция длительной операции (100 мс на каждый шаг)
                    Thread.sleep(100);

                    // СИМУЛЯЦИЯ ОШИБКИ (доп. задание 2)
                    // На 50% прогрессе с вероятностью 30% генерируем ошибку
                    if (mSimulateError && i == 50 && mRandom.nextInt(100) < 30) {
                        throw new Exception("Симуляция сетевой ошибки на 50% прогресса");
                    }

                    // ПУБЛИКАЦИЯ ПРОГРЕССА
                    // publishProgress() вызывает onProgressUpdate() в UI-потоке
                    publishProgress(i, max);
                }

                // Успешное завершение
                return "Загрузка завершена! Загружено " + max + " элементов";

            } catch (InterruptedException e) {
                // Поток был прерван (например, при отмене задачи)
                return "Загрузка прервана";
            } catch (Exception e) {
                // Обработка других ошибок (доп. задание 2)
                return "ОШИБКА: " + e.getMessage();
            }
        }

        /**
         * Выполняется в UI-потоке при вызове publishProgress()
         * Используется для обновления ProgressBar и текста прогресса
         *
         * @param values - значения, переданные в publishProgress()
         */
        @Override
        protected void onProgressUpdate(Integer... values) {
            int current = values[0]; // Текущий шаг
            int total = values[1];   // Всего шагов
            int percent = (current * 100) / total; // Процент выполнения

            // Обновление ProgressBar
            mProgressBar.setProgress(percent);

            // Обновление текста прогресса
            mProgressText.setText("Прогресс: " + percent + "% (" + current + "/" + total + ")");
        }

        /**
         * Выполняется в UI-потоке после завершения doInBackground()
         *
         * @param result - результат, возвращенный из doInBackground()
         */
        @Override
        protected void onPostExecute(String result) {
            // Отображаем результат
            mResultText.setText(result);

            // Разблокируем кнопки
            mStartLoadingButton.setEnabled(true);
            mErrorLoadingButton.setEnabled(true);
            mCancelLoadingButton.setEnabled(false);

            // Показываем Toast с результатом
            Toast.makeText(BackgroundDemoActivity.this, result, Toast.LENGTH_LONG).show();
        }

        /**
         * Выполняется в UI-потоке при отмене задачи
         * Вызывается после вызова cancel()
         *
         * @param result - результат, который мог быть передан
         */
        @Override
        protected void onCancelled(String result) {
            // Отображаем сообщение об отмене
            mResultText.setText(result != null ? result : "Загрузка отменена");

            // Разблокируем кнопки
            mStartLoadingButton.setEnabled(true);
            mErrorLoadingButton.setEnabled(true);
            mCancelLoadingButton.setEnabled(false);
        }
    }

    // ==================== ПАРАЛЛЕЛЬНЫЕ ЗАДАЧИ (доп. задание 3) ====================

    /**
     * Запуск параллельных задач
     * Создает и запускает три независимые задачи загрузки
     */
    private void startParallelTasks() {
        // Очищаем список задач
        mParallelTasks.clear();
        mParallelRunning = true;

        // Блокируем/разблокируем кнопки
        mStartParallelButton.setEnabled(false);
        mStopParallelButton.setEnabled(true);

        // Сбрасываем все ProgressBar'ы и тексты
        for (int i = 0; i < 3; i++) {
            mParallelProgressBars[i].setProgress(0);
            mParallelTexts[i].setText("Загрузка...");
        }

        // Создаем и запускаем три задачи с разной скоростью
        // Задача 1: быстрая (50 мс на шаг)
        ParallelLoadingTask task1 = new ParallelLoadingTask(0, 50, "Задача 1");
        // Задача 2: средняя (100 мс на шаг)
        ParallelLoadingTask task2 = new ParallelLoadingTask(1, 100, "Задача 2");
        // Задача 3: медленная (150 мс на шаг)
        ParallelLoadingTask task3 = new ParallelLoadingTask(2, 150, "Задача 3");

        // Добавляем задачи в список
        mParallelTasks.add(task1);
        mParallelTasks.add(task2);
        mParallelTasks.add(task3);

        // Запускаем все задачи
        // executeOnExecutor() с THREAD_POOL_EXECUTOR позволяет параллельное выполнение
        task1.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, 100);
        task2.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, 100);
        task3.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, 100);

        Toast.makeText(this, "Запущено 3 параллельные задачи", Toast.LENGTH_SHORT).show();
    }

    /**
     * Остановка всех параллельных задач
     */
    private void stopAllParallelTasks() {
        mParallelRunning = false;

        // Отменяем все задачи в списке
        for (ParallelLoadingTask task : mParallelTasks) {
            if (task != null) {
                task.cancel(true);
            }
        }

        // Очищаем список
        mParallelTasks.clear();

        // Обновляем UI
        for (int i = 0; i < 3; i++) {
            mParallelTexts[i].setText("Остановлено");
        }

        // Обновляем состояние кнопок
        mStartParallelButton.setEnabled(true);
        mStopParallelButton.setEnabled(false);

        Toast.makeText(this, "Все задачи остановлены", Toast.LENGTH_SHORT).show();
    }

    /**
     * Внутренний класс для параллельной загрузки (доп. задание 3)
     * Отдельный AsyncTask для каждой параллельной задачи
     */
    private class ParallelLoadingTask extends AsyncTask<Integer, Integer, String> {

        /** Индекс задачи (0, 1 или 2) для обновления соответствующего ProgressBar */
        private int mTaskIndex;

        /** Задержка между шагами в миллисекундах */
        private long mDelay;

        /** Имя задачи для отображения */
        private String mTaskName;

        /**
         * Конструктор задачи
         * @param index - индекс задачи (0-2)
         * @param delay - задержка между шагами
         * @param name - имя задачи
         */
        public ParallelLoadingTask(int index, long delay, String name) {
            this.mTaskIndex = index;
            this.mDelay = delay;
            this.mTaskName = name;
        }

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            mParallelTexts[mTaskIndex].setText(mTaskName + ": начинается...");
        }

        @Override
        protected String doInBackground(Integer... params) {
            int max = params[0];

            try {
                for (int i = 1; i <= max; i++) {
                    // Проверка отмены
                    if (isCancelled() || !mParallelRunning) {
                        return "Остановлено";
                    }

                    // Эмуляция работы с заданной задержкой
                    Thread.sleep(mDelay);

                    // Публикация прогресса
                    publishProgress(i, max);
                }
                return mTaskName + ": завершена";
            } catch (InterruptedException e) {
                return mTaskName + ": прервана";
            }
        }

        @Override
        protected void onProgressUpdate(Integer... values) {
            int current = values[0];
            int total = values[1];
            int percent = (current * 100) / total;

            // Обновляем ProgressBar для этой задачи
            mParallelProgressBars[mTaskIndex].setProgress(percent);
            mParallelTexts[mTaskIndex].setText(mTaskName + ": " + percent + "%");
        }

        @Override
        protected void onPostExecute(String result) {
            mParallelTexts[mTaskIndex].setText(result);

            // Проверяем, все ли задачи завершены
            checkAllParallelTasksCompleted();
        }

        @Override
        protected void onCancelled(String result) {
            mParallelTexts[mTaskIndex].setText(mTaskName + ": отменена");
            checkAllParallelTasksCompleted();
        }
    }

    /**
     * Проверка завершения всех параллельных задач
     * Если все задачи завершены, разблокирует кнопку запуска
     */
    private void checkAllParallelTasksCompleted() {
        // Считаем количество завершенных задач
        int completedCount = 0;
        for (int i = 0; i < 3; i++) {
            String text = mParallelTexts[i].getText().toString();
            if (text.contains("завершена") || text.contains("отменена") ||
                    text.contains("прервана") || text.contains("Остановлено")) {
                completedCount++;
            }
        }

        // Если все три задачи завершены
        if (completedCount == 3) {
            mStartParallelButton.setEnabled(true);
            mStopParallelButton.setEnabled(false);
            Toast.makeText(this, "Все параллельные задачи завершены", Toast.LENGTH_SHORT).show();
        }
    }
}