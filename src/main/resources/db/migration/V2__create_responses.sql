CREATE TABLE responses (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    survey_id      bigint      NOT NULL REFERENCES surveys (id),
    survey_version integer     NOT NULL,
    answers        jsonb       NOT NULL,
    submitted_at   timestamptz NOT NULL DEFAULT now()
);
