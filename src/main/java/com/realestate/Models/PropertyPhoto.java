package com.realestate.Models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "property_photo")
public class PropertyPhoto {

//    private static final String UPLOAD_DIR = "/images/";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "is_primary")
    private boolean isPrimary;

    @Column(name = "version")
    private int version;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "image_position")
    private Integer imagePosition;

    @Column(name = "room_id")
    private Long room;

    @ManyToOne(cascade = {CascadeType.PERSIST, CascadeType.MERGE, CascadeType.REFRESH})
    @NotFound(action = NotFoundAction.IGNORE)
    @JoinColumn(name = "property_id")
    private Property property;

    public String getPropertyPhotoPath() {
        return "/realestate/PropertyPhotos/" + this.fileName;
    }
}
