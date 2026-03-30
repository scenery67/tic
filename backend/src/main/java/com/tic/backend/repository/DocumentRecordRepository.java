package com.tic.backend.repository;

import com.tic.backend.domain.DocumentRecord;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRecordRepository extends JpaRepository<DocumentRecord, Long> {

    List<DocumentRecord> findAllByOrderByUpdatedAtDesc();
}
