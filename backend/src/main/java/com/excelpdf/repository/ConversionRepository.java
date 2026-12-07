package com.excelpdf.repository;

import com.excelpdf.entity.Conversion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConversionRepository extends JpaRepository<Conversion, Long> {

    @EntityGraph(attributePaths = {"uploadedFile"})
    List<Conversion> findAllByOrderByConversionDateDesc();

    @EntityGraph(attributePaths = {"uploadedFile"})
    Optional<Conversion> findWithFileById(Long id);
}
