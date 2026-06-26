package com.corelite.reporting.service;

import com.corelite.reporting.model.TransactionDocument;
import com.corelite.reporting.repository.TransactionElasticRepository;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReportingService {

    private final TransactionElasticRepository elasticRepository;
    private final ElasticsearchOperations elasticsearchOperations;

    public ReportingService(TransactionElasticRepository elasticRepository,
                           ElasticsearchOperations elasticsearchOperations) {
        this.elasticRepository = elasticRepository;
        this.elasticsearchOperations = elasticsearchOperations;
    }

    public void indexTransaction(TransactionDocument document) {
        elasticRepository.save(document);
    }

    public List<TransactionDocument> searchTransactions(String accountId, String receiverName) {
        if (receiverName != null && !receiverName.isEmpty()) {
            Criteria criteria = new Criteria("accountId").is(accountId)
                    .and(new Criteria("receiverName").matches(receiverName));
            CriteriaQuery query = new CriteriaQuery(criteria);
            SearchHits<TransactionDocument> hits = elasticsearchOperations.search(query, TransactionDocument.class);
            return hits.getSearchHits().stream()
                    .map(hit -> hit.getContent())
                    .collect(Collectors.toList());
        }
        return elasticRepository.findByAccountId(accountId);
    }

    public Map<String, Object> getSpendingByCategory(String accountId) {
        Criteria criteria = new Criteria("accountId").is(accountId)
                .and(new Criteria("status").is("COMPLETED"));
        CriteriaQuery query = new CriteriaQuery(criteria);
        SearchHits<TransactionDocument> hits = elasticsearchOperations.search(query, TransactionDocument.class);

        Map<String, Double> categoryTotals = hits.getSearchHits().stream()
                .map(hit -> hit.getContent())
                .collect(Collectors.groupingBy(
                        TransactionDocument::getCategory,
                        Collectors.summingDouble(doc -> doc.getAmount().doubleValue())
                ));

        return Map.of("accountId", accountId, "categories", categoryTotals);
    }
}
