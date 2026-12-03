

-- ---------------------------------------------------------------------
-- USUARIO
-- "senha" guarda o hash BCrypt (60 caracteres), nunca a senha pura.
-- ---------------------------------------------------------------------
CREATE TABLE usuario (
                         id       BIGSERIAL    PRIMARY KEY,
                         username VARCHAR(50)  NOT NULL,
                         senha    VARCHAR(255) NOT NULL,

                         CONSTRAINT uk_usuario_username UNIQUE (username)
);


-- ---------------------------------------------------------------------
-- ROLE (PLAYER, ADMIN)
-- No getAuthorities() do UserDetails, use "ROLE_" + nome
-- para que hasRole("ADMIN") funcione.
-- ---------------------------------------------------------------------
CREATE TABLE role (
                      id   BIGSERIAL   PRIMARY KEY,
                      nome VARCHAR(20) NOT NULL,

                      CONSTRAINT uk_role_nome UNIQUE (nome)
);


-- ---------------------------------------------------------------------
-- USUARIO_ROLE (N:N entre usuario e role)
-- Mapeie com @ManyToMany + @JoinTable(name = "usuario_role")
-- ---------------------------------------------------------------------
CREATE TABLE usuario_role (
                              usuario_id BIGINT NOT NULL,
                              role_id    BIGINT NOT NULL,

                              CONSTRAINT pk_usuario_role PRIMARY KEY (usuario_id, role_id),
                              CONSTRAINT fk_usuario_role_usuario FOREIGN KEY (usuario_id)
                                  REFERENCES usuario (id),
                              CONSTRAINT fk_usuario_role_role FOREIGN KEY (role_id)
                                  REFERENCES role (id)
);

CREATE INDEX idx_usuario_role_role ON usuario_role (role_id);


-- ---------------------------------------------------------------------
-- CLASSE (Guerreiro, Mago, Arqueiro...) com os atributos base
-- ---------------------------------------------------------------------
CREATE TABLE classe (
                        id          BIGSERIAL   PRIMARY KEY,
                        nome        VARCHAR(50) NOT NULL,
                        hp_base     INTEGER     NOT NULL,
                        ataque_base INTEGER     NOT NULL,
                        defesa_base INTEGER     NOT NULL,

);


-- ---------------------------------------------------------------------
-- PERSONAGEM (um usuario tem vários personagens; cada um tem uma classe)
-- ---------------------------------------------------------------------
CREATE TABLE personagem (
                            id         BIGSERIAL    PRIMARY KEY,
                            nome       VARCHAR(100) NOT NULL,
                            hp         INTEGER      NOT NULL,
                            ouro       INTEGER      NOT NULL DEFAULT 0,
                            andar      INTEGER      NOT NULL DEFAULT 1,
                            usuario_id BIGINT       NOT NULL,
                            classe_id  BIGINT       NOT NULL,

                            CONSTRAINT fk_personagem_usuario FOREIGN KEY (usuario_id)
                                REFERENCES usuario (id),
                            CONSTRAINT fk_personagem_classe FOREIGN KEY (classe_id)
                                REFERENCES classe (id),
);

CREATE INDEX idx_personagem_usuario ON personagem (usuario_id);
CREATE INDEX idx_personagem_classe  ON personagem (classe_id);


-- ---------------------------------------------------------------------
-- AVENTURA (cada aventura pertence a um personagem)
-- status: guarde o enum como texto -> @Enumerated(EnumType.STRING)
-- ---------------------------------------------------------------------
CREATE TABLE aventura (
                          id            BIGSERIAL   PRIMARY KEY,
                          status        VARCHAR(30) NOT NULL,
                          personagem_id BIGINT      NOT NULL,

                          CONSTRAINT fk_aventura_personagem FOREIGN KEY (personagem_id)
                              REFERENCES personagem (id) ON DELETE CASCADE
);

CREATE INDEX idx_aventura_personagem ON aventura (personagem_id);


-- ---------------------------------------------------------------------
-- ITEM (cada item pertence a um personagem)
-- ---------------------------------------------------------------------
CREATE TABLE item (
                      id            BIGSERIAL    PRIMARY KEY,
                      nome          VARCHAR(100) NOT NULL,
                      descricao     VARCHAR(255),
                      bonus         INTEGER      NOT NULL DEFAULT 0,
                      personagem_id BIGINT       NOT NULL,

                      CONSTRAINT fk_item_personagem FOREIGN KEY (personagem_id)
                          REFERENCES personagem (id)
);

CREATE INDEX idx_item_personagem ON item (personagem_id);