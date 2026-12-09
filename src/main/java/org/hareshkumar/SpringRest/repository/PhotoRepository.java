// PhotoRepository.java
package org.hareshkumar.SpringRest.repository;

import org.hareshkumar.SpringRest.model.Photo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PhotoRepository extends JpaRepository<Photo, Long> {

    List<Photo> findByAlbumId(long id);

}