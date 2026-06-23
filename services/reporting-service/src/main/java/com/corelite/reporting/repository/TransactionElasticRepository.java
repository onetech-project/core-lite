package com.corelite.reporting.repository;

import com.corelite.reporting.model.TransactionDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import java.util.List;

public interface TransactionElasticRepository extends ElasticsearchRepository<TransactionDocument, String> {
    List<TransactionDocument> findByAccountId(String accountId);
}
