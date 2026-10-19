package itmo.soa.worker.repository;

import itmo.soa.worker.entity.WorkerEntity;

import java.util.List;

public record WorkerPageResult(
        List<WorkerEntity> items,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
