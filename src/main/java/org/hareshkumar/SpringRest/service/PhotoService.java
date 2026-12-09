// PhotoService.java
package org.hareshkumar.SpringRest.service;

import java.util.List;
import java.util.Optional;

import org.hareshkumar.SpringRest.model.Photo;
import org.hareshkumar.SpringRest.repository.PhotoRepository;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;

@Service
public class PhotoService {

    private final PhotoRepository photoRepository;

    PhotoService(PhotoRepository photoRepository) {
        this.photoRepository = photoRepository;
    }

    public Photo save(@NonNull Photo photo) {
        return photoRepository.save(photo);
    }

    public Optional<Photo> findById(long id) {
        return photoRepository.findById(id);
    }

    public List<Photo> findByAlbumId(long id) {
        return photoRepository.findByAlbumId(id); // Fixed: Matches Repository signature
    }

    public void delete(@NonNull Photo photo) {
        photoRepository.delete(photo);
    }
}