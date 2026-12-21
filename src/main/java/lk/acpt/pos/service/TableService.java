package lk.acpt.pos.service;

import lk.acpt.pos.dto.request.TableRequest;
import lk.acpt.pos.dto.response.TableResponse;

import java.util.List;

public interface TableService {

    List<TableResponse> findAll(Boolean active);

    TableResponse create(TableRequest request);

    TableResponse update(Long id, TableRequest request);

    void delete(Long id);
}
