package org.hareshkumar.SpringRest.repository;

import org.hareshkumar.SpringRest.model.Album;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;



public interface AlbumRepository extends JpaRepository<Album, Long> {
 
    List<Album> findByAccount_id(long id);
}
