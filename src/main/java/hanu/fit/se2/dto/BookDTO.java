package hanu.fit.se2.dto;

import hanu.fit.se2.model.Category;
import hanu.fit.se2.model.User.User;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
public class BookDTO {
    private Long id;
    private String encodedId;
    private String bookCover;
    private String description;
    private String name;
    private String author;
    private Double price;
    private Integer stockQuantity;
    private User user;
    private Set<Category> categories;
    private Integer publicationYear;
}