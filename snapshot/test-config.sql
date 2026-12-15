-- Test configuration for the UI tests (run.sh) and the backend tests.
--
-- Applied to a temporary copy of the test database (snapshot/photracs.db,
-- the only test database since 2026-12-14) before the backend starts; the
-- dev database never sees it. It adds forms and views for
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
-- - Every form element has its Editable row (since framework phase A1 the
--   seeder no longer creates them): dotted bindings false, others true.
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
(100015, 'true', NULL, 100010, 'Editable'),

(100020, 'e2eSegment', NULL, 100000, 'DataFormElement'),
(100021, 'e2eSegment_type', 'SELECT', 100020, 'DataFormElementType'),
(100022, 'photoEquipmentMarketSegment', NULL, 100020, 'DataBinding'),
(100025, 'true', NULL, 100020, 'Editable'),

(100030, 'e2eProducer', NULL, 100000, 'DataFormElement'),
(100031, 'e2eProducer_type', 'ENTITY_SELECT', 100030, 'DataFormElementType'),
(100032, 'producer', NULL, 100030, 'DataBinding'),
(100033, 'cameraProducers', NULL, 100030, 'EntityProviderRef'),
(100034, 'cameraProducerName', NULL, 100030, 'EntityRendererRef'),
(100035, 'true', NULL, 100030, 'Editable'),

(100040, 'e2eProducerFounded', NULL, 100000, 'DataFormElement'),
(100041, 'e2eProducerFounded_type', 'INPUT_NUMBER', 100040, 'DataFormElementType'),
(100042, 'producer.company.foundedYear', NULL, 100040, 'DataBinding'),
(100043, 'e2eProducer', NULL, 100040, 'ReloadOnChangeOf'),
(100045, 'false', NULL, 100040, 'Editable'),

(100050, 'e2eRelease', NULL, 100000, 'DataFormElement'),
(100051, 'e2eRelease_type', 'DATE_PICKER__YEAR_MONTH', 100050, 'DataFormElementType'),
(100052, 'releaseYear', NULL, 100050, 'DataBinding'),
(100055, 'true', NULL, 100050, 'Editable'),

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
(100173, 'e2eMappingsByExpression', NULL, 100170, 'ViewNodeProviderRef'),
(100174, 'col_mount', NULL, 100170, 'TableColumn'),
(100175, 'cameraLensMount', NULL, 100174, 'TableColumnKey'),
(100176, 'Lens Mount', NULL, 100174, 'TableColumnHeader'),
(100177, 'lensMountCaption', NULL, 100174, 'TableColumnRendererRef'),

-- Its own provider and filter expression (framework phase T), a copy of
-- the photo app's mountsForCurrentProducer / producerMountFilter, so this
-- test does not depend on app configuration that G9b2 removes. The body
-- is on one line: TestDatabaseSession splits statements at lines ending in ';'.
(100180, 'e2eMappingFilter', NULL, -1, 'Expression'),
(100181, 'INJECTABLE_CLASS', 'INJECTABLE_CLASS', 100180, 'ExpressionType'),
(100182, 'FILTER', 'FILTER', 100180, 'InjectableBaseClass'),
(100183, '@Override public void execute() { CameraProducer p = (CameraProducer) getInjectionContext().getEditorEntity(); if (p == null || p.getId() == null) { setResult(isNull("cameraProducer.id")); return; } setResult(comparison("cameraProducer.id", FilterOperator.EQUALS, p.getId())); }', NULL, 100180, 'ExpressionBody'),
(100184, 'Test copy of producerMountFilter: mappings of the edited producer', NULL, 100180, 'ExpressionDescription'),
(100190, 'e2eMappingsByExpression', NULL, -1, 'EntityProvider'),
(100191, 'CAMERA_LENS_MOUNT_2_CAMERA_PRODUCER', 'CAMERA_LENS_MOUNT_2_CAMERA_PRODUCER', 100190, 'EntityProviderEntityType'),
(100192, 'e2eMappingFilter', NULL, 100190, 'FilterInjectableRef'),
(100193, 'sortByMountName', NULL, 100190, 'SortField'),
(100194, 'cameraLensMount.name', NULL, 100193, 'SortFieldField'),
(100195, 'ASC', 'ASC', 100193, 'SortDirection'),

-- A table by parentReference (framework phase G9b1, gridElement.md G9): a
-- producer form whose mount table shows the producer's mappings through
-- the unfiltered provider allLensMountMappings. "+" opens e2eMappingForm;
-- the server sets the mapping's cameraProducer, also over a value sent
-- for e2eOwner. e2eCameras shows the cameras of a mapping, a nullable
-- reference: cameras without a mapping never show.
(100200, 'e2eParentForm', NULL, -1, 'DataForm'),
(100201, 'e2eParentForm_entity', 'CAMERA_PRODUCER', 100200, 'DataFormEntityType'),
(100210, 'e2eProducerCompany', NULL, 100200, 'DataFormElement'),
(100211, 'e2eProducerCompany_type', 'ENTITY_SELECT', 100210, 'DataFormElementType'),
(100212, 'company', NULL, 100210, 'DataBinding'),
(100213, 'allCompanies', NULL, 100210, 'EntityProviderRef'),
(100214, 'companyName', NULL, 100210, 'EntityRendererRef'),
(100215, 'true', NULL, 100210, 'Editable'),
(100220, 'e2eMounts', NULL, 100200, 'DataFormElement'),
(100221, 'e2eMounts_type', 'GRID', 100220, 'DataFormElementType'),
(100222, 'allLensMountMappings', NULL, 100220, 'EntityProviderRef'),
(100223, 'cameraProducer', NULL, 100220, 'ParentReference'),
(100224, 'true', NULL, 100220, 'Editable'),
(100225, 'col_mount', NULL, 100220, 'GridTableColumn'),
(100226, 'cameraLensMount', NULL, 100225, 'GridTableColumnKey'),
(100227, 'Lens Mount', NULL, 100225, 'GridTableColumnHeader'),
(100228, 'lensMountCaption', NULL, 100225, 'GridTableColumnRendererRef'),

(100240, 'e2eMappingForm', NULL, -1, 'DataForm'),
(100241, 'e2eMappingForm_entity', 'CAMERA_LENS_MOUNT_2_CAMERA_PRODUCER', 100240, 'DataFormEntityType'),
(100250, 'e2eMount', NULL, 100240, 'DataFormElement'),
(100251, 'e2eMount_type', 'ENTITY_SELECT', 100250, 'DataFormElementType'),
(100252, 'cameraLensMount', NULL, 100250, 'DataBinding'),
(100253, 'allCameraLensMounts', NULL, 100250, 'EntityProviderRef'),
(100254, 'lensMountCaption', NULL, 100250, 'EntityRendererRef'),
(100255, 'true', NULL, 100250, 'Editable'),
(100260, 'e2eOwner', NULL, 100240, 'DataFormElement'),
(100261, 'e2eOwner_type', 'ENTITY_SELECT', 100260, 'DataFormElementType'),
(100262, 'cameraProducer', NULL, 100260, 'DataBinding'),
(100263, 'allCameraProducers', NULL, 100260, 'EntityProviderRef'),
(100264, 'cameraProducerName', NULL, 100260, 'EntityRendererRef'),
(100265, 'true', NULL, 100260, 'Editable'),
(100270, 'e2eCameras', NULL, 100240, 'DataFormElement'),
(100271, 'e2eCameras_type', 'GRID', 100270, 'DataFormElementType'),
(100272, 'cameras', NULL, 100270, 'EntityProviderRef'),
(100273, 'cameraLensMount2CameraProducer', NULL, 100270, 'ParentReference'),
(100275, 'col_name', NULL, 100270, 'GridTableColumn'),
(100276, 'name', NULL, 100275, 'GridTableColumnKey'),
(100277, 'Name', NULL, 100275, 'GridTableColumnHeader'),

-- Two more tables of e2eParentForm for pending rows (G9b2): the producer's
-- own mounts (a mount form with its own table of mappings: rows of a
-- pending row) and the producer's cameras (opens the app's camera form).
(100280, 'e2eOwnMounts', NULL, 100200, 'DataFormElement'),
(100281, 'e2eOwnMounts_type', 'GRID', 100280, 'DataFormElementType'),
(100282, 'allCameraLensMounts', NULL, 100280, 'EntityProviderRef'),
(100283, 'producer', NULL, 100280, 'ParentReference'),
(100284, 'true', NULL, 100280, 'Editable'),
(100285, 'col_name', NULL, 100280, 'GridTableColumn'),
(100286, 'name', NULL, 100285, 'GridTableColumnKey'),
(100287, 'Name', NULL, 100285, 'GridTableColumnHeader'),
(100290, 'e2eCamerasOfProducer', NULL, 100200, 'DataFormElement'),
(100291, 'e2eCamerasOfProducer_type', 'GRID', 100290, 'DataFormElementType'),
(100292, 'cameras', NULL, 100290, 'EntityProviderRef'),
(100293, 'producer', NULL, 100290, 'ParentReference'),
(100294, 'true', NULL, 100290, 'Editable'),
(100295, 'col_name', NULL, 100290, 'GridTableColumn'),
(100296, 'name', NULL, 100295, 'GridTableColumnKey'),
(100297, 'Name', NULL, 100295, 'GridTableColumnHeader'),

(100300, 'e2eMountForm', NULL, -1, 'DataForm'),
(100301, 'e2eMountForm_entity', 'CAMERA_LENS_MOUNT', 100300, 'DataFormEntityType'),
(100310, 'e2eMountName', NULL, 100300, 'DataFormElement'),
(100311, 'e2eMountName_type', 'TEXTAREA', 100310, 'DataFormElementType'),
(100312, 'name', NULL, 100310, 'DataBinding'),
(100315, 'true', NULL, 100310, 'Editable'),
(100320, 'e2eMountMappings', NULL, 100300, 'DataFormElement'),
(100321, 'e2eMountMappings_type', 'GRID', 100320, 'DataFormElementType'),
(100322, 'allLensMountMappings', NULL, 100320, 'EntityProviderRef'),
(100323, 'cameraLensMount', NULL, 100320, 'ParentReference'),
(100324, 'true', NULL, 100320, 'Editable'),
(100325, 'col_owner', NULL, 100320, 'GridTableColumn'),
(100326, 'cameraProducer', NULL, 100325, 'GridTableColumnKey'),
(100327, 'Producer', NULL, 100325, 'GridTableColumnHeader'),
(100328, 'cameraProducerName', NULL, 100325, 'GridTableColumnRendererRef'),

-- G9c1: each table names the form of its rows (as V0005 does for the app),
-- and a table without provider: its rows come from its form's entity,
-- "+" is hidden (allowAdd false), editing a row still works.
(100235, 'e2eMappingForm', NULL, 100220, 'GridDataFormRef'),
(100279, 'e2eMountForm', NULL, 100280, 'GridDataFormRef'),
(100278, 'camera', NULL, 100290, 'GridDataFormRef'),
(100331, 'e2eMappingForm', NULL, 100320, 'GridDataFormRef'),
(100242, 'Mount mapping', NULL, 100240, 'DataFormLabel'),
(100340, 'e2eFormRows', NULL, 100200, 'DataFormElement'),
(100341, 'e2eFormRows_type', 'GRID', 100340, 'DataFormElementType'),
(100342, 'e2eMappingForm', NULL, 100340, 'GridDataFormRef'),
(100343, 'cameraProducer', NULL, 100340, 'ParentReference'),
(100344, 'false', NULL, 100340, 'GridAllowAdd'),
(100345, 'true', NULL, 100340, 'Editable'),
(100346, 'col_mount', NULL, 100340, 'GridTableColumn'),
(100347, 'cameraLensMount', NULL, 100346, 'GridTableColumnKey'),
(100348, 'Lens Mount', NULL, 100346, 'GridTableColumnHeader'),
(100349, 'lensMountCaption', NULL, 100346, 'GridTableColumnRendererRef'),
-- Form e2eSearch (filteredEntitySelect.md F9): a reference field over all
-- 503 cameras, searchable above 50 candidates, and a small one over the 4
-- lens mounts that keeps its plain list. Unbound: the elements have no
-- DataBinding and the form no entity (like testForm): it is not saved
-- (round 16 X5).
(100350, 'e2eSearch', NULL, -1, 'DataForm'),
(100360, 'e2eAnyCamera', NULL, 100350, 'DataFormElement'),
(100361, 'e2eAnyCamera_type', 'ENTITY_SELECT', 100360, 'DataFormElementType'),
(100362, 'cameras', NULL, 100360, 'EntityProviderRef'),
(100363, 'e2eCameraCaption', NULL, 100360, 'EntityRendererRef'),
(100364, 'true', NULL, 100360, 'Editable'),
(100370, 'e2eAnyProducer', NULL, 100350, 'DataFormElement'),
(100371, 'e2eAnyProducer_type', 'ENTITY_SELECT', 100370, 'DataFormElementType'),
(100372, 'allCameraProducers', NULL, 100370, 'EntityProviderRef'),
(100373, 'cameraProducerName', NULL, 100370, 'EntityRendererRef'),
(100374, 'true', NULL, 100370, 'Editable'),
(100380, 'e2eCameraCaption', NULL, -1, 'EntityRenderer'),
(100381, 'CAMERA', 'CAMERA', 100380, 'EntityRendererEntityType'),
(100382, '{{name}}', NULL, 100380, 'EntityRendererTemplate'),
(100383, 'name', NULL, 100380, 'EntityRendererSearchField'),
-- Enum options (FC2, dataForms.md): a RADIO_GROUP bound to the enum
-- CameraLens.mountCertainty gets the enum's constants as its options (the
-- SELECT e2eSegment above does the same for Camera's market segment). A
-- list of lenses opens the form; "+" is hidden (a lens needs its model).
(100400, 'e2eLensFields', NULL, -1, 'DataForm'),
(100401, 'e2eLensFields_entity', 'CAMERA_LENS', 100400, 'DataFormEntityType'),
(100402, 'E2E lens fields', NULL, 100400, 'DataFormLabel'),
(100410, 'e2eCertainty', NULL, 100400, 'DataFormElement'),
(100411, 'e2eCertainty_type', 'RADIO_GROUP', 100410, 'DataFormElementType'),
(100412, 'mountCertainty', NULL, 100410, 'DataBinding'),
(100415, 'true', NULL, 100410, 'Editable'),
(100420, 'e2eLensesList', NULL, 100100, 'ViewNode'),
(100421, 'e2eLensesList_type', 'ENTITY_LIST', 100420, 'ViewNodeType'),
(100422, 'E2E Lenses', NULL, 100420, 'ViewNodeLabel'),
(100423, 'lensesByProducer', NULL, 100420, 'ViewNodeProviderRef'),
(100424, 'e2eLensFields', NULL, 100420, 'ViewNodeDataFormRef'),
(100425, 'false', NULL, 100420, 'ViewNodeAllowAdd'),
(100426, 'col_model', NULL, 100420, 'TableColumn'),
(100427, 'model.name', NULL, 100426, 'TableColumnKey'),
(100428, 'Lens', NULL, 100426, 'TableColumnHeader'),
(100429, 'col_mount', NULL, 100420, 'TableColumn'),
(100430, 'mount.name', NULL, 100429, 'TableColumnKey'),
(100431, 'Mount', NULL, 100429, 'TableColumnHeader');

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
