-- Impede, no próprio banco, duas respostas à mesma questão dentro do mesmo simulado
-- (a regra já existia no serviço; isto cobre cliques simultâneos).
-- Respostas de treino têm simulado_id nulo e não são afetadas: o banco aceita vários NULL.
ALTER TABLE resposta_questao ADD CONSTRAINT uk_resposta_simulado_questao UNIQUE (simulado_id, questao_id);
