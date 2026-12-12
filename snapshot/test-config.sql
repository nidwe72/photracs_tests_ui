-- Test configuration for the UI tests (run.sh) and the backend tests.
--
-- Applied to a temporary copy of the test database before the backend
-- starts; the dev database never sees it. It adds forms and views for
-- cases the photo app's own configuration does not cover (field types,
-- dotted bindings, deep menus, a list view on a provider with an
-- expression filter).
--
-- Rules:
-- - Rows use ids >= 100000. Everything in that range is deleted first,
--   so the file can be applied to the same copy again.
-- - Types are looked up by code (app_config_type.code), never by id.
--   A row whose type does not exist is not inserted; the caller compares
--   the row count (see the check query at the end).
-- - Parent -1 means the root AppConfig node.
-- - Configuration elements refer to each other by code (provider,
--   renderer, form), as in the real configuration.

DELETE FROM app_config_object WHERE id >= 100000;

CREATE TEMP TABLE test_config_rows (
    id INTEGER PRIMARY KEY,
    code TEXT NOT NULL,
    enum_value TEXT,
    parent INTEGER NOT NULL,
    type TEXT NOT NULL
);

INSERT INTO test_config_rows (id, code, enum_value, parent, type) VALUES
-- Form e2eFields on Camera: field types and a dotted binding.
(100000, 'e2eFields', NULL, -1, 'DataForm'),
(100001, 'e2eFields_entity', 'CAMERA', 100000, 'DataFormEntityType'),

(100010, 'e2eName', NULL, 100000, 'DataFormElement'),
(100011, 'e2eName_type', 'TEXTAREA', 100010, 'DataFormElementType'),
(100012, 'name', NULL, 100010, 'DataBinding'),

(100020, 'e2eSegment', NULL, 100000, 'DataFormElement'),
(100021, 'e2eSegment_type', 'SELECT', 100020, 'DataFormElementType'),
(100022, 'photoEquipmentMarketSegment', NULL, 100020, 'DataBinding'),

(100030, 'e2eProducer', NULL, 100000, 'DataFormElement'),
(100031, 'e2eProducer_type', 'ENTITY_SELECT', 100030, 'DataFormElementType'),
(100032, 'producer', NULL, 100030, 'DataBinding'),
(100033, 'cameraProducers', NULL, 100030, 'EntityProviderRef'),
(100034, 'cameraProducerName', NULL, 100030, 'EntityRendererRef'),

(100040, 'e2eProducerFounded', NULL, 100000, 'DataFormElement'),
(100041, 'e2eProducerFounded_type', 'DATE_PICKER__YEAR_MONTH', 100040, 'DataFormElementType'),
(100042, 'producer.foundationYear', NULL, 100040, 'DataBinding'),
(100043, 'e2eProducer', NULL, 100040, 'ReloadOnChangeOf'),

(100050, 'e2eRelease', NULL, 100000, 'DataFormElement'),
(100051, 'e2eRelease_type', 'DATE_PICKER__YEAR_MONTH', 100050, 'DataFormElementType'),
(100052, 'releaseYear', NULL, 100050, 'DataBinding'),

-- Menu group e2e with a 5-level chain and two list views.
(100100, 'e2e', NULL, -1, 'ViewNode'),
(100101, 'e2e_type', 'GROUP', 100100, 'ViewNodeType'),
(100102, 'E2E Tests', NULL, 100100, 'ViewNodeLabel'),

(100110, 'e2eLevel2', NULL, 100100, 'ViewNode'),
(100111, 'e2eLevel2_type', 'GROUP', 100110, 'ViewNodeType'),
(100112, 'Level 2', NULL, 100110, 'ViewNodeLabel'),

(100120, 'e2eLevel3', NULL, 100110, 'ViewNode'),
(100121, 'e2eLevel3_type', 'GROUP', 100120, 'ViewNodeType'),
(100122, 'Level 3', NULL, 100120, 'ViewNodeLabel'),

(100130, 'e2eLevel4', NULL, 100120, 'ViewNode'),
(100131, 'e2eLevel4_type', 'GROUP', 100130, 'ViewNodeType'),
(100132, 'Level 4', NULL, 100130, 'ViewNodeLabel'),

(100140, 'e2eLevel5', NULL, 100130, 'ViewNode'),
(100141, 'e2eLevel5_type', 'ENTITY_LIST', 100140, 'ViewNodeType'),
(100142, 'Level 5', NULL, 100140, 'ViewNodeLabel'),
(100143, 'cameras', NULL, 100140, 'ViewNodeProviderRef'),
(100144, 'camera', NULL, 100140, 'ViewNodeDataFormRef'),
(100145, 'col_name', NULL, 100140, 'TableColumn'),
(100146, 'name', NULL, 100145, 'TableColumnKey'),
(100147, 'Name', NULL, 100145, 'TableColumnHeader'),

-- List of cameras opening the e2eFields form.
(100150, 'e2eFieldsList', NULL, 100100, 'ViewNode'),
(100151, 'e2eFieldsList_type', 'ENTITY_LIST', 100150, 'ViewNodeType'),
(100152, 'E2E Fields', NULL, 100150, 'ViewNodeLabel'),
(100153, 'cameras', NULL, 100150, 'ViewNodeProviderRef'),
(100154, 'e2eFields', NULL, 100150, 'ViewNodeDataFormRef'),
(100155, 'col_name', NULL, 100150, 'TableColumn'),
(100156, 'name', NULL, 100155, 'TableColumnKey'),
(100157, 'Name', NULL, 100155, 'TableColumnHeader'),
(100158, 'col_producer', NULL, 100150, 'TableColumn'),
(100159, 'producer', NULL, 100158, 'TableColumnKey'),
(100160, 'Producer', NULL, 100158, 'TableColumnHeader'),
(100161, 'cameraProducerName', NULL, 100158, 'TableColumnRendererRef'),

-- List view on a provider with an expression filter (forms only).
(100170, 'e2eExpressionProvider', NULL, 100100, 'ViewNode'),
(100171, 'e2eExpressionProvider_type', 'ENTITY_LIST', 100170, 'ViewNodeType'),
(100172, 'Expression provider', NULL, 100170, 'ViewNodeLabel'),
(100173, 'mountsForCurrentProducer', NULL, 100170, 'ViewNodeProviderRef'),
(100174, 'col_mount', NULL, 100170, 'TableColumn'),
(100175, 'cameraLensMount', NULL, 100174, 'TableColumnKey'),
(100176, 'Lens Mount', NULL, 100174, 'TableColumnHeader'),
(100177, 'lensMountCaption', NULL, 100174, 'TableColumnRendererRef');

INSERT INTO app_config_object (id, code, enum_value, parent_object_id, type_id)
SELECT r.id, r.code, r.enum_value,
       CASE WHEN r.parent = -1
            THEN (SELECT o.id FROM app_config_object o
                  JOIN app_config_type t ON t.id = o.type_id
                  WHERE o.parent_object_id IS NULL AND t.code = 'AppConfig'
                  ORDER BY o.id LIMIT 1)
            ELSE r.parent END,
       t.id
FROM test_config_rows r
JOIN app_config_type t ON t.code = r.type
ORDER BY r.id;

-- Check: prints "test-config rows <expected> <inserted>". Callers fail
-- when the two numbers differ (a type code that does not exist).
SELECT 'test-config rows',
       (SELECT count(*) FROM test_config_rows),
       (SELECT count(*) FROM app_config_object WHERE id >= 100000);

DROP TABLE test_config_rows;
