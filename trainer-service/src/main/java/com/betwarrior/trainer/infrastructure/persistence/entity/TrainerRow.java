package com.betwarrior.trainer.infrastructure.persistence.entity;

import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

@Table("trainer")
public record TrainerRow(@Id UUID id, @Version Long version) {
}
