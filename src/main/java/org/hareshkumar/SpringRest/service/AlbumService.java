// AlbumService.java
package org.hareshkumar.SpringRest.service;

import java.util.List;
import java.util.Optional;

import org.hareshkumar.SpringRest.model.Album;
import org.hareshkumar.SpringRest.repository.AlbumRepository;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;

@Service
public class AlbumService {
    
    private final AlbumRepository albumRepository;

    AlbumService(AlbumRepository albumRepository) {
        this.albumRepository = albumRepository;
    }

    public Album save(@NonNull Album album){
        return albumRepository.save(album);
    }

    public List<Album> findByAccount_id(long id){
        return albumRepository.findByAccount_id(id);
    }

    public Optional<Album> findById(long id){
        return albumRepository.findById(id);
    }

    public void delete(@NonNull Album album) {
        albumRepository.delete(album);
    }

    // ✅ ADDED THIS METHOD: Allows the controller to fetch all albums for Admins
    public List<Album> findAll() {
        return albumRepository.findAll();
    }
}