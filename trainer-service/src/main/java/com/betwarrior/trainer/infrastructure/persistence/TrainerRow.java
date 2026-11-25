package com.betwarrior.trainer.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

@Table("trainer")
record TrainerRow(@Id UUID id, @Version Long version) {
}
