package com.avigeya.projectboard.config;

import com.avigeya.projectboard.domain.Project;
import com.avigeya.projectboard.domain.Task;
import com.avigeya.projectboard.domain.User;
import com.avigeya.projectboard.repository.ProjectRepository;
import com.avigeya.projectboard.repository.TaskRepository;
import com.avigeya.projectboard.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@Component
public class DataInitializer implements CommandLineRunner {

    // --- НОВИНКА: Карты для хранения связей ---
    // Ключ - старый ID из CSV, Значение - новый сохраненный объект
    private final Map<Long, User> userMap = new HashMap<>();
    private final Map<Long, Project> projectMap = new HashMap<>();


    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;

    @Autowired
    public DataInitializer(UserRepository userRepository, ProjectRepository projectRepository, TaskRepository taskRepository) {
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (userRepository.count() > 0) {
            System.out.println("База данных уже содержит данные. Инициализация пропущена.");
            return;
        }

        System.out.println("Начата загрузка реальных данных из CSV...");

        loadUsers();
        loadProjects();
        loadTasks(); // <-- Теперь мы вызываем загрузку задач!

        System.out.println("Загрузка всех данных успешно завершена!");
    }

    private void loadUsers() throws Exception {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("AvigeyaProjectDataBase - Users.csv");
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {

            String line;
            reader.readLine();

            while ((line = reader.readLine()) != null) {
                String[] columns = line.split(",");

                if (columns.length > 4) {
                    User user = new User();
                    user.setName(columns[1]);
                    user.setRole(columns[4]);
                    if (columns.length > 5) {
                        user.setDescription(columns[5]);
                    }

                    User savedUser = userRepository.save(user); // Сохраняем и получаем объект с новым ID
                    long oldId = Long.parseLong(columns[0]);   // Читаем старый ID
                    userMap.put(oldId, savedUser);              // Сохраняем в карту
                }
            }
        }
    }

    private void loadProjects() throws Exception {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("AvigeyaProjectDataBase - Projects.csv");
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {

            String line;
            reader.readLine();

            while ((line = reader.readLine()) != null) {
                String[] columns = line.split(",");
                if (columns.length > 1) {
                    Project project = new Project();
                    project.setName(columns[1]);
                    if (columns.length > 2) {
                        project.setDescription(columns[2]);
                    }

                    Project savedProject = projectRepository.save(project);
                    long oldId = Long.parseLong(columns[0]);
                    projectMap.put(oldId, savedProject);
                }
            }
        }
    }

    // --- НОВЫЙ МЕТОД ДЛЯ ЗАГРУЗКИ ЗАДАЧ ---
    private void loadTasks() throws Exception {
        // Даты, которые мы будем подставлять для всех задач
        LocalDate defaultStartDate = LocalDate.of(2025, 8, 15);
        LocalDate defaultFinishDate = LocalDate.of(2025, 8, 31);

        try (InputStream is = getClass().getClassLoader().getResourceAsStream("AvigeyaProjectDataBase - Tasks.csv");
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {

            String line;
            reader.readLine(); // Пропускаем заголовки

            while ((line = reader.readLine()) != null) {
                String[] columns = line.split(",");
                if (columns.length < 8) continue; // Упростили проверку, т.к. даты не читаем

                Task task = new Task();
                task.setName(columns[1]);

                // Устанавливаем связи, находя объекты в наших картах
                if (!columns[3].isEmpty()) {
                    long projectId = Long.parseLong(columns[3]);
                    task.setProject(projectMap.get(projectId));
                }
                if (!columns[4].isEmpty()) {
                    long curatorId = Long.parseLong(columns[4]);
                    task.setCurator(userMap.get(curatorId));
                }
                if (!columns[7].isEmpty()) {
                    long authorId = Long.parseLong(columns[7]);
                    task.setAuthor(userMap.get(authorId));
                }

                // Устанавливаем остальные поля
                if (!columns[6].isEmpty()) {
                    task.setPriority(Integer.parseInt(columns[6]));
                }

                // --- Устанавливаем наши даты по умолчанию ---
                task.setStartDate(defaultStartDate);
                task.setFinishDate(defaultFinishDate);

                // Проверяем, что все нужные связи установились, чтобы избежать ошибок
                if (task.getProject() != null && task.getCurator() != null && task.getAuthor() != null) {
                    taskRepository.save(task);
                } else {
                    System.out.println("Пропущена задача из-за отсутствия связи: " + task.getName());
                }
            }
        }
    }
}