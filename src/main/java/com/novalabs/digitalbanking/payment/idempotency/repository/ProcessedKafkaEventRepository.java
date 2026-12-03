package com.novalabs.digitalbanking.payment.idempotency.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ProcessedKafkaEventRepository {

    private static final String INSERT_SQL = """
            INSERT INTO processed_kafka_events
                (consumer_name, event_id, topic)
            VALUES (?, ?, ?) 
            ON CONFLICT (consumer_name, event_id)
            DO NOTHING
            """;

    private final JdbcTemplate jdbcTemplate;

    public ProcessedKafkaEventRepository(JdbcTemplate jdbcTemplate){
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean claimEvent(
            String consumerName,
            String eventId,
            String topic
    ){
        int rowsInserted = jdbcTemplate.update(
                INSERT_SQL,
                consumerName,
                eventId,
                topic
        );

        return rowsInserted == 1;
    }
}
