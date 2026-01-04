# Spring Boot Web Application (SE2 Midterm)

A comprehensive Java-based web application developed using the Spring Boot framework. This project demonstrates a secure, server-side rendered application architecture with robust data management.

## 🚀 Features

*   **MVC Architecture:** Follows the Model-View-Controller design pattern using Spring MVC.
*   **Security:** Implements **Spring Security** for authentication and authorization.
*   **Server-Side Rendering:** Uses **Thymeleaf** with layout dialects for dynamic HTML generation.
*   **Database Interaction:** Utilizes **Spring Data JPA** and **Hibernate** for efficient ORM with MySQL.
*   **Validation:** Integrated input validation using Bean Validation API.
*   **Caching:** configured with Spring Cache abstraction.
*   **Email Support:** Built-in email sending capabilities via Spring Boot Starter Mail.

## 🛠 Tech Stack

*   **Language:** Java 17
*   **Framework:** Spring Boot 3.4
*   **Template Engine:** Thymeleaf
*   **Database:** MySQL
*   **Utilities:** Lombok, Hashids, ModelMapper (implied)

## 📦 Installation & Run

1.  **Prerequisites:**
    *   Java Development Kit (JDK) 17+
    *   Maven
    *   MySQL Database

2.  **Configuration:**
    *   Update `src/main/resources/application.properties` with your MySQL database credentials and mail server settings.

3.  **Build & Run:**
    ```bash
    ./mvnw spring-boot:run
    ```
    
4.  **Access:**
    *   The application typically runs on `http://localhost:8080`.

## 📄 License
Private / Academic
