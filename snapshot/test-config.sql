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
-- Its tree, as V0071 writes it for the template {{name}} (renderables.md
-- RN11): one Field reading name. The snapshot holds V0071 since release
-- 0.7.0, so test rows carry their trees themselves.
(100384, 'name', NULL, 100380, 'Field'),
(100385, 'name', NULL, 100384, 'FieldPath'),
-- Enum options (FC2, dataForms.md): a RADIO_GROUP bound to the enum
-- CameraLens.mountCertainty gets the enum's constants as its options (the
-- SELECT e2eSegment above does the same for Camera's market segment). A
-- list of lenses opens the form; "+" is hidden (a lens needs its version; the
-- column reads the model through the version since lens model update A3c-2).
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
(100427, 'version.model.name', NULL, 100426, 'TableColumnKey'),
(100428, 'Lens', NULL, 100426, 'TableColumnHeader'),
(100429, 'col_mount', NULL, 100420, 'TableColumn'),
(100430, 'mount.name', NULL, 100429, 'TableColumnKey'),
(100431, 'Mount', NULL, 100429, 'TableColumnHeader'),
-- Validity rules (FC1, validity.md): form e2eValidity on lens models. A year
-- range rule with its own message (a class), a rule on a dropdown (kind
-- OTHER fails), a cross-field rule with the
-- standard text (a snippet), and a field whose rule and
-- visibility rule crash or give no answer for chosen values. The focal
-- part (a mandatory 'focal to' shown only for VARIOFOCAL and RANGE, a
-- locked field with a rule that always fails) is on the lens form
-- e2eLensValidity below (lens model update A3b-2: focal moved to the lens). The lens
-- producer form e2eValidityParent has a table of lens models (pending rows);
-- the year rule also reads the row's producer (VR2.3: a row of an unsaved
-- producer passes on its Submit and is named on the producer's Save). The
-- lists E2E Validity and E2E Validity producers open the two forms (UI tests,
-- CW51A W5b). The two year fields bind the model's fromEarliest and toLatest
-- (lens model update A2c; year and yearTo before).
-- The text field e2eVDesign binds the model's datingReason since lens model
-- update B8 (the design column of the model was dropped, V0058).
(100500, 'e2eValidity', NULL, -1, 'DataForm'),
(100501, 'e2eValidity_entity', 'CAMERA_LENS_MODEL', 100500, 'DataFormEntityType'),
(100502, 'E2E validity', NULL, 100500, 'DataFormLabel'),
(100510, 'e2eVName', NULL, 100500, 'DataFormElement'),
(100511, 'e2eVName_type', 'INPUT_STRING', 100510, 'DataFormElementType'),
(100512, 'name', NULL, 100510, 'DataBinding'),
(100515, 'true', NULL, 100510, 'Editable'),
(100520, 'e2eVKind', NULL, 100500, 'DataFormElement'),
(100521, 'e2eVKind_type', 'SELECT', 100520, 'DataFormElementType'),
(100522, 'kind', NULL, 100520, 'DataBinding'),
(100525, 'true', NULL, 100520, 'Editable'),
(100526, 'e2eVKindRule', NULL, 100520, 'ValidityRule'),
(100527, 'e2eKindNotOther', NULL, 100526, 'ValidityExpressionRef'),
(100530, 'e2eVYear', NULL, 100500, 'DataFormElement'),
(100531, 'e2eVYear_type', 'INPUT_NUMBER', 100530, 'DataFormElementType'),
(100532, 'fromEarliest', NULL, 100530, 'DataBinding'),
(100535, 'true', NULL, 100530, 'Editable'),
(100536, 'e2eVYearRule', NULL, 100530, 'ValidityRule'),
(100537, 'e2eYearInRange', NULL, 100536, 'ValidityExpressionRef'),
(100540, 'e2eVYearTo', NULL, 100500, 'DataFormElement'),
(100541, 'e2eVYearTo_type', 'INPUT_NUMBER', 100540, 'DataFormElementType'),
(100542, 'toLatest', NULL, 100540, 'DataBinding'),
(100545, 'true', NULL, 100540, 'Editable'),
(100546, 'e2eVYearToRule', NULL, 100540, 'ValidityRule'),
(100547, 'e2eYearToNotBeforeYear', NULL, 100546, 'ValidityExpressionRef'),
(100580, 'e2eVDesign', NULL, 100500, 'DataFormElement'),
(100581, 'e2eVDesign_type', 'INPUT_STRING', 100580, 'DataFormElementType'),
(100582, 'datingReason', NULL, 100580, 'DataBinding'),
(100585, 'true', NULL, 100580, 'Editable'),
(100586, 'e2eVDesignRule', NULL, 100580, 'ValidityRule'),
(100587, 'e2eDesignCheck', NULL, 100586, 'ValidityExpressionRef'),
(100588, 'e2eVDesignVisible', NULL, 100580, 'VisibilityRule'),
(100589, 'e2eDesignVisibleByName', NULL, 100588, 'VisibilityExpressionRef'),
(100600, 'e2eYearInRange', NULL, -1, 'Expression'),
(100601, 'INJECTABLE_CLASS', 'INJECTABLE_CLASS', 100600, 'ExpressionType'),
(100602, 'BOOLEAN_VALUE', 'BOOLEAN_VALUE', 100600, 'InjectableBaseClass'),
(100603, 'private String message; @Override public void execute() { CameraLensModel m = (CameraLensModel) getInjectionContext().getEditorEntity(); Integer y = m == null ? null : m.getFromEarliest(); if (y == null) { setResult(true); return; } if (y.intValue() < 1700 || y.intValue() > 2100) { message = "Year must be between 1700 and 2100."; setResult(false); return; } CameraLensProducer p = m.getProducer(); Integer from = p == null ? null : p.getFromYear(); message = "Year must not be before the producer''s first year " + from + "."; setResult(from == null || y.intValue() >= from.intValue()); } @Override public String getMessage() { return message; }', NULL, 100600, 'ExpressionBody'),
(100604, 'Test: fromEarliest empty or 1700..2100 and not before the producer''s first year (a missing producer is fine), with its own message', NULL, 100600, 'ExpressionDescription'),
(100610, 'e2eYearToNotBeforeYear', NULL, -1, 'Expression'),
(100611, 'INJECTABLE_SNIPPET', 'INJECTABLE_SNIPPET', 100610, 'ExpressionType'),
(100612, 'BOOLEAN_VALUE', 'BOOLEAN_VALUE', 100610, 'InjectableBaseClass'),
(100613, 'CameraLensModel m = (CameraLensModel) getInjectionContext().getEditorEntity(); setResult(m == null || m.getFromEarliest() == null || m.getToLatest() == null || m.getToLatest().intValue() >= m.getFromEarliest().intValue());', NULL, 100610, 'ExpressionBody'),
(100614, 'Test: toLatest not before fromEarliest (a snippet: standard text)', NULL, 100610, 'ExpressionDescription'),
(100620, 'e2eFocalToNotBelowFrom', NULL, -1, 'Expression'),
(100621, 'INJECTABLE_SNIPPET', 'INJECTABLE_SNIPPET', 100620, 'ExpressionType'),
(100622, 'BOOLEAN_VALUE', 'BOOLEAN_VALUE', 100620, 'InjectableBaseClass'),
(100623, 'CameraLens l = (CameraLens) getInjectionContext().getEditorEntity(); setResult(l == null || l.getFocalMin() == null || l.getFocalMax() == null || l.getFocalMax().doubleValue() >= l.getFocalMin().doubleValue());', NULL, 100620, 'ExpressionBody'),
(100624, 'Test: focal to not below focal from', NULL, 100620, 'ExpressionDescription'),
(100630, 'e2eHasFocalRange', NULL, -1, 'Expression'),
(100631, 'INJECTABLE_SNIPPET', 'INJECTABLE_SNIPPET', 100630, 'ExpressionType'),
(100632, 'BOOLEAN_VALUE', 'BOOLEAN_VALUE', 100630, 'InjectableBaseClass'),
(100633, 'CameraLens l = (CameraLens) getInjectionContext().getEditorEntity(); setResult(l != null && (l.getFocalKind() == FocalKind.VARIOFOCAL || l.getFocalKind() == FocalKind.RANGE));', NULL, 100630, 'ExpressionBody'),
(100634, 'Test: shown for VARIOFOCAL and RANGE lenses only', NULL, 100630, 'ExpressionDescription'),
(100640, 'e2eNeverEditable', NULL, -1, 'Expression'),
(100641, 'INJECTABLE_SNIPPET', 'INJECTABLE_SNIPPET', 100640, 'ExpressionType'),
(100642, 'BOOLEAN_VALUE', 'BOOLEAN_VALUE', 100640, 'InjectableBaseClass'),
(100643, 'setResult(false);', NULL, 100640, 'ExpressionBody'),
(100644, 'Test: never editable (a locked field)', NULL, 100640, 'ExpressionDescription'),
(100650, 'e2eAlwaysInvalid', NULL, -1, 'Expression'),
(100651, 'INJECTABLE_SNIPPET', 'INJECTABLE_SNIPPET', 100650, 'ExpressionType'),
(100652, 'BOOLEAN_VALUE', 'BOOLEAN_VALUE', 100650, 'InjectableBaseClass'),
(100653, 'setResult(false);', NULL, 100650, 'ExpressionBody'),
(100654, 'Test: always invalid (on a locked field it is skipped)', NULL, 100650, 'ExpressionDescription'),
(100660, 'e2eDesignCheck', NULL, -1, 'Expression'),
(100661, 'INJECTABLE_CLASS', 'INJECTABLE_CLASS', 100660, 'ExpressionType'),
(100662, 'BOOLEAN_VALUE', 'BOOLEAN_VALUE', 100660, 'InjectableBaseClass'),
(100663, 'private String message; @Override public void execute() { CameraLensModel m = (CameraLensModel) getInjectionContext().getEditorEntity(); String s = m == null ? null : m.getDatingReason(); if ("crash".equals(s)) throw new IllegalStateException("design rule crashed"); if ("none".equals(s)) return; message = "Design " + s + " is not allowed."; setResult(!"bad".equals(s)); } @Override public String getMessage() { return message; }', NULL, 100660, 'ExpressionBody'),
(100664, 'Test: crashes on crash, no answer on none, false on bad (message computed in execute)', NULL, 100660, 'ExpressionDescription'),
(100670, 'e2eDesignVisibleByName', NULL, -1, 'Expression'),
(100671, 'INJECTABLE_SNIPPET', 'INJECTABLE_SNIPPET', 100670, 'ExpressionType'),
(100672, 'BOOLEAN_VALUE', 'BOOLEAN_VALUE', 100670, 'InjectableBaseClass'),
(100673, 'CameraLensModel m = (CameraLensModel) getInjectionContext().getEditorEntity(); String n = m == null ? null : m.getName(); if (n != null && n.startsWith("visCrash")) throw new IllegalStateException("visibility crashed"); if (n != null && n.startsWith("visNone")) return; setResult(true);', NULL, 100670, 'ExpressionBody'),
(100674, 'Test: visibility crashes or gives no answer for chosen names', NULL, 100670, 'ExpressionDescription'),
(100680, 'e2eKindNotOther', NULL, -1, 'Expression'),
(100681, 'INJECTABLE_CLASS', 'INJECTABLE_CLASS', 100680, 'ExpressionType'),
(100682, 'BOOLEAN_VALUE', 'BOOLEAN_VALUE', 100680, 'InjectableBaseClass'),
(100683, '@Override public void execute() { CameraLensModel m = (CameraLensModel) getInjectionContext().getEditorEntity(); setResult(m == null || m.getKind() != CameraLensKind.OTHER); } @Override public String getMessage() { return "Kind OTHER is not allowed here."; }', NULL, 100680, 'ExpressionBody'),
(100684, 'Test: a picked value with a message (kind OTHER fails)', NULL, 100680, 'ExpressionDescription'),
(100700, 'e2eValidityParent', NULL, -1, 'DataForm'),
(100701, 'e2eValidityParent_entity', 'CAMERA_LENS_PRODUCER', 100700, 'DataFormEntityType'),
(100702, 'e2eVPCompany', NULL, 100700, 'DataFormElement'),
(100703, 'e2eVPCompany_type', 'ENTITY_SELECT', 100702, 'DataFormElementType'),
(100704, 'company', NULL, 100702, 'DataBinding'),
(100705, 'allCompanies', NULL, 100702, 'EntityProviderRef'),
(100706, 'companyName', NULL, 100702, 'EntityRendererRef'),
(100707, 'true', NULL, 100702, 'Editable'),
(100710, 'e2eVPFromYear', NULL, 100700, 'DataFormElement'),
(100711, 'e2eVPFromYear_type', 'INPUT_NUMBER', 100710, 'DataFormElementType'),
(100712, 'fromYear', NULL, 100710, 'DataBinding'),
(100715, 'true', NULL, 100710, 'Editable'),
(100720, 'e2eVPModels', NULL, 100700, 'DataFormElement'),
(100721, 'e2eVPModels_type', 'GRID', 100720, 'DataFormElementType'),
(100722, 'e2eValidity', NULL, 100720, 'GridDataFormRef'),
(100723, 'producer', NULL, 100720, 'ParentReference'),
(100724, 'true', NULL, 100720, 'Editable'),
(100725, 'col_name', NULL, 100720, 'GridTableColumn'),
(100726, 'name', NULL, 100725, 'GridTableColumnKey'),
(100727, 'Name', NULL, 100725, 'GridTableColumnHeader'),
(100740, 'e2eValidityList', NULL, 100100, 'ViewNode'),
(100741, 'e2eValidityList_type', 'ENTITY_LIST', 100740, 'ViewNodeType'),
(100742, 'E2E Validity', NULL, 100740, 'ViewNodeLabel'),
(100743, 'allLensModels', NULL, 100740, 'ViewNodeProviderRef'),
(100744, 'e2eValidity', NULL, 100740, 'ViewNodeDataFormRef'),
(100745, 'false', NULL, 100740, 'ViewNodeAllowAdd'),
(100746, 'col_name', NULL, 100740, 'TableColumn'),
(100747, 'name', NULL, 100746, 'TableColumnKey'),
(100748, 'Lens model', NULL, 100746, 'TableColumnHeader'),
(100750, 'e2eValidityParentList', NULL, 100100, 'ViewNode'),
(100751, 'e2eValidityParentList_type', 'ENTITY_LIST', 100750, 'ViewNodeType'),
(100752, 'E2E Validity producers', NULL, 100750, 'ViewNodeLabel'),
(100753, 'allLensProducers', NULL, 100750, 'ViewNodeProviderRef'),
(100754, 'e2eValidityParent', NULL, 100750, 'ViewNodeDataFormRef'),
(100756, 'col_company', NULL, 100750, 'TableColumn'),
(100757, 'company.name', NULL, 100756, 'TableColumnKey'),
(100758, 'Company', NULL, 100756, 'TableColumnHeader'),
(100759, 'col_from', NULL, 100750, 'TableColumn'),
(100760, 'fromYear', NULL, 100759, 'TableColumnKey'),
(100761, 'From', NULL, 100759, 'TableColumnHeader'),
-- Year picker (FC3, dataForms.md; CW51A W6): form e2eYearPicker on lens
-- models with two YEAR_PICKER elements. The picker has no range of its
-- own; the year rules of e2eValidity above catch wrong years. The list
-- E2E Year picker opens the form (UI test YearPickerTest). The two pickers
-- bind fromEarliest and toLatest (lens model update A2c; year and yearTo before).
(100800, 'e2eYearPicker', NULL, -1, 'DataForm'),
(100801, 'e2eYearPicker_entity', 'CAMERA_LENS_MODEL', 100800, 'DataFormEntityType'),
(100802, 'E2E year picker', NULL, 100800, 'DataFormLabel'),
(100810, 'e2eYPName', NULL, 100800, 'DataFormElement'),
(100811, 'e2eYPName_type', 'INPUT_STRING', 100810, 'DataFormElementType'),
(100812, 'name', NULL, 100810, 'DataBinding'),
(100815, 'true', NULL, 100810, 'Editable'),
(100820, 'e2eYPYear', NULL, 100800, 'DataFormElement'),
(100821, 'e2eYPYear_type', 'YEAR_PICKER', 100820, 'DataFormElementType'),
(100822, 'fromEarliest', NULL, 100820, 'DataBinding'),
(100825, 'true', NULL, 100820, 'Editable'),
(100826, 'e2eYPYearRule', NULL, 100820, 'ValidityRule'),
(100827, 'e2eYearInRange', NULL, 100826, 'ValidityExpressionRef'),
(100830, 'e2eYPYearTo', NULL, 100800, 'DataFormElement'),
(100831, 'e2eYPYearTo_type', 'YEAR_PICKER', 100830, 'DataFormElementType'),
(100832, 'toLatest', NULL, 100830, 'DataBinding'),
(100835, 'true', NULL, 100830, 'Editable'),
(100836, 'e2eYPYearToRule', NULL, 100830, 'ValidityRule'),
(100837, 'e2eYearToNotBeforeYear', NULL, 100836, 'ValidityExpressionRef'),
(100840, 'e2eYearPickerList', NULL, 100100, 'ViewNode'),
(100841, 'e2eYearPickerList_type', 'ENTITY_LIST', 100840, 'ViewNodeType'),
(100842, 'E2E Year picker', NULL, 100840, 'ViewNodeLabel'),
(100843, 'allLensModels', NULL, 100840, 'ViewNodeProviderRef'),
(100844, 'e2eYearPicker', NULL, 100840, 'ViewNodeDataFormRef'),
(100845, 'false', NULL, 100840, 'ViewNodeAllowAdd'),
(100846, 'col_name', NULL, 100840, 'TableColumn'),
(100847, 'name', NULL, 100846, 'TableColumnKey'),
(100848, 'Lens model', NULL, 100846, 'TableColumnHeader'),
-- a yes/no column (UI test BooleanCellsTest; the app's lens model list lost
-- its Doubtful column in lens model update A2c)
(100849, 'col_milestone', NULL, 100840, 'TableColumn'),
(100850, 'milestone', NULL, 100849, 'TableColumnKey'),
(100851, 'Milestone', NULL, 100849, 'TableColumnHeader'),
-- Validity rules on a lens (lens model update A3b-2; before on e2eValidity
-- over the model's focal fields): form e2eLensValidity with the focal kind,
-- the lens's from earliest year (a whole number; fromYear until lens model
-- update B1, V0043), focal from, a mandatory 'focal to'
-- shown only for VARIOFOCAL and RANGE (reloads on the focal kind; rule
-- e2eFocalToNotBelowFrom, a body calling getFocalMin()), and the locked
-- largest aperture tele with a rule that always fails. The list E2E Lens
-- validity opens it (UI test ValidityRulesTest).
(100860, 'e2eLensValidity', NULL, -1, 'DataForm'),
(100861, 'e2eLensValidity_entity', 'CAMERA_LENS', 100860, 'DataFormEntityType'),
(100862, 'E2E lens validity', NULL, 100860, 'DataFormLabel'),
(100863, 'e2eVFocalKind', NULL, 100860, 'DataFormElement'),
(100864, 'e2eVFocalKind_type', 'SELECT', 100863, 'DataFormElementType'),
(100865, 'focalKind', NULL, 100863, 'DataBinding'),
(100866, 'true', NULL, 100863, 'Editable'),
(100867, 'e2eVFromYear', NULL, 100860, 'DataFormElement'),
(100868, 'e2eVFromYear_type', 'INPUT_NUMBER', 100867, 'DataFormElementType'),
(100869, 'fromEarliest', NULL, 100867, 'DataBinding'),
(100870, 'true', NULL, 100867, 'Editable'),
(100871, 'e2eVFocalFrom', NULL, 100860, 'DataFormElement'),
(100872, 'e2eVFocalFrom_type', 'INPUT_NUMBER', 100871, 'DataFormElementType'),
(100873, 'focalMin', NULL, 100871, 'DataBinding'),
(100874, 'true', NULL, 100871, 'Editable'),
(100875, 'e2eVFocalTo', NULL, 100860, 'DataFormElement'),
(100876, 'e2eVFocalTo_type', 'INPUT_NUMBER', 100875, 'DataFormElementType'),
(100877, 'focalMax', NULL, 100875, 'DataBinding'),
(100878, 'true', NULL, 100875, 'Mandatory'),
(100879, 'e2eVFocalKind', NULL, 100875, 'ReloadOnChangeOf'),
(100880, 'true', NULL, 100875, 'Editable'),
(100881, 'e2eVFocalToRule', NULL, 100875, 'ValidityRule'),
(100882, 'e2eFocalToNotBelowFrom', NULL, 100881, 'ValidityExpressionRef'),
(100883, 'e2eVFocalToVisible', NULL, 100875, 'VisibilityRule'),
(100884, 'e2eHasFocalRange', NULL, 100883, 'VisibilityExpressionRef'),
(100885, 'e2eVApertureTo', NULL, 100860, 'DataFormElement'),
(100886, 'e2eVApertureTo_type', 'INPUT_NUMBER', 100885, 'DataFormElementType'),
(100887, 'largestApertureTele', NULL, 100885, 'DataBinding'),
(100888, 'e2eVApertureToLocked', NULL, 100885, 'EditabilityRule'),
(100889, 'e2eNeverEditable', NULL, 100888, 'EditabilityExpressionRef'),
(100890, 'false', NULL, 100885, 'Editable'),
(100891, 'e2eVApertureToRule', NULL, 100885, 'ValidityRule'),
(100892, 'e2eAlwaysInvalid', NULL, 100891, 'ValidityExpressionRef'),
(100900, 'e2eLensValidityList', NULL, 100100, 'ViewNode'),
(100901, 'e2eLensValidityList_type', 'ENTITY_LIST', 100900, 'ViewNodeType'),
(100902, 'E2E Lens validity', NULL, 100900, 'ViewNodeLabel'),
(100903, 'lensesByProducer', NULL, 100900, 'ViewNodeProviderRef'),
(100904, 'e2eLensValidity', NULL, 100900, 'ViewNodeDataFormRef'),
(100905, 'false', NULL, 100900, 'ViewNodeAllowAdd'),
(100906, 'col_model', NULL, 100900, 'TableColumn'),
(100907, 'version.model.name', NULL, 100906, 'TableColumnKey'),
(100908, 'Lens', NULL, 100906, 'TableColumnHeader');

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

-- Positions of e2eCameraCaption's list members, as V0069 and V0071 write
-- them (metamodel.md MM4): the search field 1, its tree piece 2.
UPDATE app_config_object SET position = 1 WHERE id = 100383;
UPDATE app_config_object SET position = 2 WHERE id = 100384;

-- Check: prints "test-config rows <expected> <inserted>". Callers fail
-- when the two numbers differ (a type code that does not exist).
SELECT 'test-config rows',
       (SELECT count(*) FROM test_config_rows),
       (SELECT count(*) FROM app_config_object WHERE id >= 100000);

DROP TABLE test_config_rows;
