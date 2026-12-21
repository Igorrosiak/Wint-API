-- What fills the demo profiles beyond their posts, so the account people sign in with shows a complete page.
-- Local profile only, like R__local_demo_data.sql, which runs first. Fictional people and companies.

insert into skills (id, user_id, name, description, icon, created_at, updated_at, version) values
  ('01a25700-0020-7000-8000-000000000001', '01a1ef4b-ca10-7809-91c9-bc701e7ea419', 'Java', 'APIs com Spring Boot, do domínio à observabilidade', 'java', now(), now(), 0),
  ('01a25700-0020-7000-8000-000000000002', '01a1ef4b-ca10-7809-91c9-bc701e7ea419', 'React', 'Interfaces acessíveis com TypeScript e TanStack Query', 'react', now(), now(), 0),
  ('01a25700-0020-7000-8000-000000000003', '01a1ef4b-ca10-7809-91c9-bc701e7ea419', 'PostgreSQL', 'Modelagem, índices e leitura de planos de execução', 'postgresql', now(), now(), 0),
  ('01a25700-0020-7000-8000-000000000004', '01a1ef4b-ca10-7809-91c9-bc701e7ea419', 'TypeScript', 'Contratos tipados de ponta a ponta', 'typescript', now(), now(), 0),
  ('01a25700-0020-7000-8000-000000000005', '01a1ef4b-ca10-7809-91c9-bc701e7ea419', 'Docker', 'Imagens enxutas e ambientes reproduzíveis', 'docker', now(), now(), 0),
  ('01a25700-0020-7000-8000-000000000006', '01a1ef4b-ca10-7809-91c9-bc701e7ea419', 'Spring', 'Modulith, Security e Data JPA', 'spring', now(), now(), 0)
on conflict do nothing;

insert into works (id, user_id, role, localization, start_date, end_date, tags, occupations, created_at, updated_at, version) values
  ('01a25700-0020-7000-8000-000000000007', '01a1ef4b-ca10-7809-91c9-bc701e7ea419', 'Desenvolvedor Full Stack', 'Nuvem Clara · Remoto', date '2024-03-01', null, array['Java', 'Spring Boot', 'React', 'PostgreSQL'], array['Modernização incremental de um sistema legado, sem parar a operação', 'Desenho de APIs orientadas a contrato', 'Testes de carga e tuning de consultas'], now(), now(), 0),
  ('01a25700-0020-7000-8000-000000000008', '01a1ef4b-ca10-7809-91c9-bc701e7ea419', 'Desenvolvedor Back-end', 'Lojas Farol · Florianópolis, SC', date '2022-01-10', date '2024-02-20', array['Java', 'Docker', 'RabbitMQ'], array['Integração com meios de pagamento', 'Migração de tarefas agendadas para eventos'], now(), now(), 0),
  ('01a25700-0020-7000-8000-000000000009', '01a1f472-2610-7a5a-8306-d03bf38b2ffc', 'Staff Engineer', 'Rota Livre · São Paulo, SP', date '2021-06-01', null, array['Java', 'PostgreSQL', 'Kafka'], array['Arquitetura da plataforma de entregas', 'Mentoria de times de produto'], now(), now(), 0)
on conflict do nothing;

insert into curriculums (id, user_id, name, tag, image, created_at, updated_at, version) values
  ('01a25700-0020-7000-8000-00000000000a', '01a1ef4b-ca10-7809-91c9-bc701e7ea419', 'Encurtador de links', 'API', 'https://placehold.co/640x360/2c1586/ffffff/png?text=Encurtador+de+links', now(), now(), 0),
  ('01a25700-0020-7000-8000-00000000000b', '01a1ef4b-ca10-7809-91c9-bc701e7ea419', 'Painel de métricas', 'Front-end', 'https://placehold.co/640x360/2c1586/ffffff/png?text=Painel+de+metricas', now(), now(), 0),
  ('01a25700-0020-7000-8000-00000000000c', '01a1ef4b-ca10-7809-91c9-bc701e7ea419', 'Fila de e-mails', 'Back-end', 'https://placehold.co/640x360/2c1586/ffffff/png?text=Fila+de+e-mails', now(), now(), 0),
  ('01a25700-0020-7000-8000-00000000000d', '01a1f472-2610-7a5a-8306-d03bf38b2ffc', 'Roteirizador de entregas', 'Plataforma', 'https://placehold.co/640x360/2c1586/ffffff/png?text=Roteirizador', now(), now(), 0)
on conflict do nothing;

insert into blogs (id, user_id, title, description, content, published_at, created_at, updated_at, version) values
  ('01a25700-0020-7000-8000-00000000000e', '01a1ef4b-ca10-7809-91c9-bc701e7ea419', 'Paginação por cursor na prática', 'Por que OFFSET fica lento e o que usar no lugar.', 'Com OFFSET, o banco lê e descarta todas as linhas anteriores à página. Na página 1 ninguém percebe; na 10.000, a consulta trava.

Com cursor, a página começa de onde a anterior terminou: "id menor que o último visto, em ordem decrescente". É uma leitura de índice, com o mesmo custo em qualquer profundidade.

O preço: não dá para pular direto para a página 37. Em um feed, ninguém sente falta.', now() - interval '6 days', now(), now(), 0)
on conflict do nothing;

insert into recommendations (id, recipient_id, author_id, relationship, description, created_at, updated_at, version) values
  ('01a25700-0020-7000-8000-00000000000f', '01a1ef4b-ca10-7809-91c9-bc701e7ea419', '01a1f472-2610-7a5a-8306-d03bf38b2ffc', 'Trabalhamos no mesmo time', 'Transforma um problema confuso em entregas pequenas e seguras. O código que deixa para trás é fácil de mudar.', now(), now(), 0),
  ('01a25700-0020-7000-8000-000000000010', '01a1ef4b-ca10-7809-91c9-bc701e7ea419', '01a1f998-8210-71a7-b3f4-9249dc28ff90', 'Colaboramos entre front e back', 'O contrato da API sempre chegava antes da dúvida. Dá gosto de integrar.', now(), now(), 0)
on conflict do nothing;
