-- V1 summaries counted the PIT status and same-named assessment together.
UPDATE experiments e
SET e.summary=JSON_SET(e.summary, '$.NO_COVERAGE',
    (SELECT COUNT(*) FROM mutants m WHERE m.experiment_id=e.id AND m.pit_status='NO_COVERAGE'))
WHERE JSON_CONTAINS_PATH(e.summary, 'one', '$.NO_COVERAGE');
