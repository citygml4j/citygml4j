# Changelog

## [Unreleased]

### Added
- Added `withHeightPrecision` to the `CityJSONOutputFactory` for writing heights with another precision than the other
  vertex coordinates.

### Changed
- The CityJSON reader now merges geometries of the same type and LoD, except for implicit geometries.
- The CityJSON reader now prefers solids over surfaces in LoD1 if the city object can only have one of them.
- The CityJSON reader now returns children that their parent cannot hold as top-level objects. These objects and the
  members of city object groups are returned after all other top-level objects.
- The CityJSON writer now writes generic attribute sets as objects, also if they only have one attribute. Attributes
  with the same name are grouped in an array. Only sets created from a JSON array are still written as arrays.
- `ObjectWalker` now only visits inline objects and referenced geometries. References to features and other objects
  are no longer followed.

### Fixed
- Fixed wrong CityJSON reference systems being created from URLs and from compound names such as `EPSG:25832+7837`.
- Fixed LoD4 geometries of boundary surfaces being lost when writing CityJSON.
- Fixed `yearOfDemolition` being written with the year of construction in CityJSON 1.0.
- Fixed the CityJSON reader failing on large integers and losing surfaces, semantics, materials and textures in
  several cases, for example the textures of TINs.
- Fixed names and values of generic attributes in generic attribute sets being lost when writing CityJSON.
- Fixed the CityJSON reader failing or losing values if the data type given for the name of a generic attribute does
  not fit the value.
- Fixed the CityJSON reader being slow or failing for large city object groups.
- Fixed the CityJSON reader losing group members or returning them twice.
- Fixed filtered CityJSON readers not returning objects that belong to a city object group rejected by the filter.
- Fixed a `NullPointerException` in the CityJSON reader for transportation objects with missing children.
- Fixed a `NullPointerException` for tunnels and hollow spaces with furniture but without installations.
- Fixed a `StackOverflowError` for objects that refer to each other, for example storeys and building units.
- Fixed the computed envelope of ADE objects containing features and ADE objects that they only refer to.
- Fixed resolving references being slow for city models with many implicit geometries sharing the same template.
- Fixed implicit geometries of ADE objects missing in the computed envelope.
- Fixed LoD4 surfaces of doors and windows and geometries of referenced features being contained multiple times in
  `GeometryInfo`.
- Fixed LoD4 terrain intersection curves missing in `GeometryInfo`.
- Fixed `CityGMLChunkWriter` writing content twice that an XSLT transformation adds to the city model.

## [4.0.2] - 2026-12-27

### Changed
- Updated `jackson-databind` to 3.3.1.

### Fixed
- Fixed features other than city objects being lost when reading the `cityObjectMember` property of CityGML 2.0 and 1.0.
  They are now available from `CityModel.getFeatureMembers()`.
- Fixed wrong element names when writing the CityGML 3.0 ADE properties of `BuildingInstallation` and
  `BuildingConstructiveElement`.
- Fixed `unloadADE` not removing the modules of ADEs that create new module instances on each call of `getADEModules`.
- Fixed missing parent relations of child objects in setters and constructors of `ColorPlusOpacity`, `X3DMaterial`,
  `RoomHeight` and `PointCloud`.

## [4.0.1] - 2026-12-10

### Fixed
- The CityJSON reader set `isSmooth` of a material from its `transparency` value, so materials with both properties
  failed to read and were dropped.

## [4.0.0] - 2026-11-24

### Changed
- **Breaking:** Java 21 is now the minimum required version for using citygml4j.
- **Breaking:** Updated to xml-objects, gml-objects, and xal-objects 3.0.0. xml-objects 3.0.0 provides faster XML
  writing and reading with fewer allocations per element, attribute, and text value.
- **Breaking:** The address of the CityJSON metadata `pointOfContact` is now a `Map<String, Object>` instead of a
  `String`, since CityJSON 1.1 and 2.0 define it as an object. CityJSON 1.0 address strings are still supported.
- **Breaking:** Renamed `ADE.getADEWalker` to `ADE.createADEWalker`. Implementations must return a new walker instance
  on each call.
- An input filter on a non-chunking `CityGMLReader` is applied to the top-level features of a root `CityModel`, which
  is itself neither filtered nor returned.
- `CityJSONFeatureWriter` skips geometry instances whose template is not part of the header line. Templates must be
  registered with `withGlobalTemplateGeometry` to be available.
- CityJSON writers only write extensions registered for the CityJSON version being written.
- `GeometryFactory` no longer modifies or shares the coordinate lists passed to it, and rejects invalid input.
- CityJSON writers write the `children` of semantic surfaces in ascending order, so that the same input always
  produces the same output.
- Added support for non-numeric CRS codes such as `OGC:CRS84` in the CityJSON reference system (URL, URN and
  short forms).

### Fixed
- Fixed quadratic runtime when reading CityJSON files with many child objects or with child objects listed before
  their parents.
- Fixed rounding of quantized CityJSON vertices, which were truncated instead of rounded.
- Fixed the default `scale` and `translate` values of the CityJSON `transform`, which were swapped.
- Fixed the `translate` value written to the header of CityJSON feature streams.
- Fixed an exception when reading empty CityJSON feature streams or streams starting with an empty line.
- Fixed CityJSON materials and textures being shared by mistake when their hash codes collide.
- Fixed CityJSON texture coordinates being assigned to the wrong rings when an interior ring has no texture.
- Fixed CityJSON texture coordinates not being reversed together with the vertices of reversed surfaces, which
  assigned back-side textures to the wrong vertices.
- Fixed CityJSON template indexes pointing to the wrong template when a template could not be written.
- Fixed the reference point of an invalid CityJSON geometry instance being returned as `MultiPoint` geometry.
- Fixed an exception when writing CityJSON semantic surfaces whose parent surface could not be written.
- Fixed the CityJSON address `location` being lost when the address has no xAL address.
- Fixed loading CityJSON extensions with the same name for different CityJSON versions, which replaced each other.
- Fixed loading of CityGML ADEs leaving modules partially registered when the ADE is invalid.
- Fixed a failed ADE load leaving the ADE registered, so that unloading it removed the modules of another ADE
  with the same namespace.
- Fixed the default `CityGMLSchemaHandler` not including the schemas of ADEs loaded later, and an empty schema handler
  being cached forever after a failed initialization.
- Fixed `CityGMLChunkWriter`, `CityJSONWriter` and `CityJSONFeatureWriter` not closing the output on errors, and
  `CityGMLChunkWriter` not resetting the transformer after a failed write.
- Fixed `DirectPosition` objects created by the simple multi point conversion sharing their coordinate lists.
- Fixed `CityObjectGroup.setGroupMembers` not setting the group as parent of the members.
- Fixed `ObjectWalker` skipping fields of ADE superclasses and walking static fields of ADE objects.
- Fixed `DefaultReferenceResolver.getObjectsById` returning `null` instead of an empty map for `null` scopes.
- Fixed thread safety issues when iterating the listeners of the CityGML and CityJSON ADE loaders.

## [3.5.3] - 2026-11-02

### Fixed
- Fixed reflective access failures in `GMLObject.unsetProperty` under modular applications.

## [3.5.2] - 2026-10-26

### Changed
- Added `relativeToTerrain` and `relativeToWater` attributes for CityJSON semantic objects.
- Updated `jackson-databind` to 3.2.4.

### Fixed
- Fixed writing of CityGML 1.0 datasets by omitting unsupported content and correctly serializing properties whose
  types differ from later CityGML versions.
- Fixed a possible resource leak in `CityGMLWriter` when writing with a transformer.

## [3.5.1] - 2026-10-12

### Changed
- Updated `jackson-databind` to 3.2.3.

## [3.5.0] - 2026-08-25

### Changed
- **Breaking:** The CityGML writers now use `https` URLs for the default CityGML schema locations.
- The CityJSON chunk writer now supports implicit geometry references in city objects. Template geometries no longer
  need to be supplied via `CityJSONWriter.withGlobalTemplateGeometry` when they are included in a city object. When
  using `CityJSONFeatureWriter`, template geometries still need to be registered using `withGlobalTemplateGeometry`.
- Reduced the memory footprint of the `CityJSONFeatureWriter` when writing global template geometries.
- Relaxed parsing of CityJSON `"version"` strings when reading datasets to allow additional version information
  after the required `x.y` format defined by the CityJSON specification.
- Updated `jackson-databind` to version 3 for CityJSON parsing and writing.

### Fixed
- Fixed envelope computation for implicit geometries.
- Fixed parsing of XML attributes with `XMLStreamReader` implementations that return `null` for the namespace of
  non-namespaced attributes.
- Fixed the CityJSON `ChunkWriter` sample to no longer skip features in the output.

## [3.4.1] - 2026-04-17

### Changed
- `topOfConstruction` is now used as the default high reference for measured height values from CityGML 1.0/2.0
  and CityJSON.
- Added support for CityJSON 2.0.2, including the following changes:
  - `CityJSONFeatureWriter` now supports extra properties for `CityJSONFeature` via `withExtraRootProperty`.
  - CityJSON Extension version numbers can now use X.Y.Z instead of only X.Y.
- Removed `CityJSONInputFactory.createCityJSONReader(URL)`. Use `createCityJSONReader(InputStream)` with a manually
  opened stream.
- Improved the reflection-based computation of envelopes and `GeometryInfo` for ADE classes that do not implement the
  corresponding interface methods.

### Fixed
- Fixed incorrect vertex deduplication in the CityJSON `VerticesBuilder` and `TextureVerticesBuilder`.
- Fixed a `NullPointerException` in `ExtensionLoader.getExtension(name, version)` when no extension is registered for
  the given name.

## [3.4.0] - 2026-03-31

### Changed
- Updated to xml-objects 2.0.0.
  - **Breaking:** Removes the `CopyBuilder` class and the entire `org.xmlobjects.util.copy` package in favor of the
    standalone [object-copier](https://github.com/xmlobjects/object-copier) library, which provides a more
    powerful and flexible copy framework.
  - Refer to the object-copier [documentation](https://github.com/xmlobjects/object-copier) for migration details
    and examples.
- Updated to gml-objects 2.0.0.
- Updated to xal-objects 2.0.0.
- Updated to jackson-databind to 2.21.2.

## [3.3.0] - 2026-03-17

### Changed
- CityJSON address objects now use a fixed set of properties for address information (CityJSON 2.0 and 1.1 names on
  the left, CityJSON 1.0 names on the right):
  - `locality` / `LocalityName`
  - `country` / `CountryName`
  - `thoroughfareName` / `ThoroughfareName`
  - `thoroughfareNumber` / `ThoroughfareNumber`
  - `premiseName` / `PremiseName`
  - `premiseNumber` / `PremiseNumber`
  - `postalCode` / `PostalCode`
  - `postalDeliveryPoint` / `PostalDeliveryPoint` (more specific variants like `poBox` / `POBox` are also supported)
  - `postOffice` / `PostOffice`
  - `ruralDeliveryPoint` / `RuralDeliveryPoint`
  - `administrativeArea` / `AdministrativeArea`
- The CityJSON parser supports additional property names and maps them to the above properties where possible.
  Additional address tokens can be registered programmatically using the new `AddressRegistry`.

### Fixed
- Fixed the mapping of CityJSON address objects to xAL elements.

## [3.2.9] - 2026-03-06

### Changed
- Updated jackson-databind to 2.21.1.

## [3.2.8] - 2025-12-29

### Fixed
- Fixed serialization issues with xAL address objects. [xal-objects #4](https://github.com/xmlobjects/xal-objects/issues/4)

### Changed
- Removed `Copyable` interface from `CityGMLObject` and `ADEObject`.
- Updated gml-objects to 1.3.0.
- Updated xal-objects to 1.3.0.
- Updated xml-objects to 1.3.0.

## [3.2.7] - 2025-11-20

### Fixed
- Fixed `NullPointerException` when parsing GML/XML properties having an empty nil-reason list.

### Changed
- Updated gml-objects to 1.2.0.
- Updated xal-objects to 1.2.0.
- Updated xml-objects to 1.2.0.
- Updated jackson-databind to 2.20.1.

## [3.2.6] - 2025-09-27

### Changed
- Updated gml-objects to 1.1.6.
- Updated xal-objects to 1.1.6.
- Updated xml-objects to 1.1.6.
- Updated jackson-databind to 2.20.0.

## [3.2.5] - 2025-08-15

### Changed
- Updated jackson-databind to 2.19.2.

## [3.2.4] - 2025-03-04

### Fixed
- Fixed parsing of `TimePosition` values to support more ISO 8601 compliant representations.
- Fixed `include` method of `Envelope` to correctly handle empty envelopes.

## [3.2.3] - 2025-01-19

### Added
- Added `updateGeometryInfo` method to `ADEProperty`. This method can be overridden to avoid exposing your subclasses
  of `ADEProperty` to the `org.citygml4j.core` module for reflection.

### Fixed
- Fixed conversion of `GenericThematicSurface` to CityJSON depending on whether it is used as space boundary
  or as top-level feature.
- Computing envelopes is more robust against invalid input.

### Changed
- Updated gml-objects to 1.1.4.
- Updated xal-objects to 1.1.4.
- Updated xml-objects to 1.1.4.

## [3.2.2] - 2024-12-01

### Changed
- Updated jackson-databind to 2.18.2.
- Updated gml-objects to 1.1.2.
- Updated xal-objects to 1.1.2.
- Updated xml-objects to 1.1.2.

## [3.2.1] - 2024-07-15

### Changed
- CityGML `Section` and `Intersection` features are no longer converted to CityJSON due to missing support
  in CityJSON.

### Fixed
- `LandUse` features were not converted to CityJSON.
- Fixed mapping of closure surfaces to CityJSON.
- Fixed reading and writing of CityJSON storeys and building units.
- Fixed NPE when writing traffic spaces lacking a `granularity` attribute.
- Fixed writing of LoD4 multi-surfaces of `LandUse` features.
- Fixed `TimeseriesComponentProperty` to contain a `TimeseriesComponent`.

## [3.2.0] - 2024-01-29

### Changed
- **Breaking:** Java 17 is now the minimum required version for using citygml4j.
- Improved performance when resolving global references in CityJSON writers.

### Fixed
- Unknown XML content was mapped to DOM elements even if `createGenericADEContent` was set to false on the
  `CityGMLInputFactory`.
- When writing as CityJSON, surface data sharing identical properties was combined regardless of the appearance theme.

## [3.1.0] - 2023-11-03

### Added
- Added support for [CityJSON 2.0](https://www.cityjson.org/specs/2.0.0/). ([citygml-tools #50](https://github.com/citygml4j/citygml-tools/issues/50))
- Added mapping of CityGML 2.0 LoD0 point geometries to the `lod0Point` property of `AbstractSpace`.
- Added `getEncoding` method to `CityGMLReader`, which returns the input encoding if known or null if unknown.
- Added possibility to store local properties for `CityGMLChunk` objects.
- Added support for geometry templates when parsing and writing CityJSON files in JSON Lines format. The
  `"geometry-templates"` property must be placed in the `"CityJSON"` object in the first line.

### Fixed
- Fixed CityGML writer to output the `pointCloud` property of `AbstractPhysicalSpace` objects.
- Fixed the `computeEnvelope` method to also include interior nested features.
- Fixed reading of `"address"` properties for CityJSON bridges and building units.
- When parsing CityJSON, appearances of geometry templates were only mapped for the first `ImplicitGeometry` object.
  Subsequent `ImplicitGeometry` objects now correctly reference the appearances.

## [3.0.0] - 2023-04-04

### Added
- Added support for providing an XML factory when creating an instance of `CityGMLInputFactory`,
  `CityGMLSchemaHandler`, and `TransformerPipeline`.

### Changed
- **Breaking:** Removed the `@SingletonADEProperty` annotation. A singleton is now automatically created in case the
  `ObjectBuilder` for the ADE property uses the `@XMLElements` annotation with more than one target XML element.
- The `module-info.java` of the `citygml-xml` module now uses `requires transitive` for implied readability
  of the `citygml-core` module.
- Updated jackson-databind to 2.14.2.
- Updated gml-objects to 1.0.3.
- Updated xal-objects to 1.0.3.
- Updated xml-objects to 1.0.3.

### Fixed
- **Breaking:** Fixed the multiplicity of the `class` attribute of `ClearanceSpace`.
- Fixed integer overflow leading to incorrect coordinates when using `"transform"` for CityJSON output files.
  ([citygml-tools #31](https://github.com/citygml4j/citygml-tools/issues/31))
- Fixed mapping of CityGML 2.0 `ExternalReference` elements onto the internal data model.
- Avoid localization issues when internally converting strings to lower or upper case.
- Fixed class loader used in `ADERegistry` to load ADE loaders.
- Added type checks to `getDeprecatedProperties` methods to avoid class cast exceptions.

## [3.0.0-rc.5] - 2022-09-09

### Changed
- Completely revised object model for processing CityGML data based on the
  [CityGML 3.0 Conceptual Model](https://docs.ogc.org/is/20-010/20-010.html).
- Readers and writers supporting the GML/XML encoding of CityGML 3.0 (draft), 2.0 and 1.0 with optional features such
  as a feature-by-feature streaming API, feature-based filtering, applying XSLT stylesheets, resolving of XLink
  references, XML validation, and more.
- Readers and writers for [CityJSON](https://www.cityjson.org/) with support for CityJSON 1.1 and 1.0. In addition,
  the new `"CityJSONFeature"` object introduced in CityJSON 1.1 is supported for efficiently streaming large CityJSON
  files based on JSON Lines.
- Simplified API to extend the core object model with additional classes to support CityGML ADEs and CityJSON
  Extensions. A full implementation of the official CityGML 3.0 TestADE is included as example.
- Added a new `ObjectWalker` that uses the visitor pattern to let you process every feature and geometry in your
  CityGML tree with just a few lines of code. The previous walker classes have been removed.
- A new `ReferenceResolver` to easily resolve XLink references and optionally keep track of referees.
- A new `CopyBuilder` that lets you create shallow and deep copies of citygml4j objects and also copy values between
  instances of different classes using a common superclass as copy template.
- `DeprecatedProperties` attributes of object classes give access to CityGML 2.0 and 1.0 content not covered by the
  CityGML 3.0 Conceptual Model. This way, no information is lost when parsing CityGML 2.0 and 1.0 datasets.
- Updated collection of sample programs that demonstrate the use of citygml4j 3.0.
- citygml4j is now a Java module and requires Java 11 or higher.
- The library is split into a `citygml4j-core` base module and optional serialization modules adding support
  for parsing and writing different file formats.
- Replaced JAXB with [xml-objects](https://github.com/xmlobjects), a simple, lightweight and flexible XML-to-object
  mapping framework.

## [Before 3.0.0]

The changelog of previous citygml4j releases before version 3.0 is available
[here](https://github.com/citygml4j/citygml4j/blob/citygml4j-v2/CHANGES.md).

[Unreleased]: https://github.com/citygml4j/citygml4j/compare/v4.0.2..HEAD
[4.0.2]: https://github.com/citygml4j/citygml4j/releases/tag/v4.0.2
[4.0.1]: https://github.com/citygml4j/citygml4j/releases/tag/v4.0.1
[4.0.0]: https://github.com/citygml4j/citygml4j/releases/tag/v4.0.0
[3.5.3]: https://github.com/citygml4j/citygml4j/releases/tag/v3.5.3
[3.5.2]: https://github.com/citygml4j/citygml4j/releases/tag/v3.5.2
[3.5.1]: https://github.com/citygml4j/citygml4j/releases/tag/v3.5.1
[3.5.0]: https://github.com/citygml4j/citygml4j/releases/tag/v3.5.0
[3.4.1]: https://github.com/citygml4j/citygml4j/releases/tag/v3.4.1
[3.4.0]: https://github.com/citygml4j/citygml4j/releases/tag/v3.4.0
[3.3.0]: https://github.com/citygml4j/citygml4j/releases/tag/v3.3.0
[3.2.9]: https://github.com/citygml4j/citygml4j/releases/tag/v3.2.9
[3.2.8]: https://github.com/citygml4j/citygml4j/releases/tag/v3.2.8
[3.2.7]: https://github.com/citygml4j/citygml4j/releases/tag/v3.2.7
[3.2.6]: https://github.com/citygml4j/citygml4j/releases/tag/v3.2.6
[3.2.5]: https://github.com/citygml4j/citygml4j/releases/tag/v3.2.5
[3.2.4]: https://github.com/citygml4j/citygml4j/releases/tag/v3.2.4
[3.2.3]: https://github.com/citygml4j/citygml4j/releases/tag/v3.2.3
[3.2.2]: https://github.com/citygml4j/citygml4j/releases/tag/v3.2.2
[3.2.1]: https://github.com/citygml4j/citygml4j/releases/tag/v3.2.1
[3.2.0]: https://github.com/citygml4j/citygml4j/releases/tag/v3.2.0
[3.1.0]: https://github.com/citygml4j/citygml4j/releases/tag/v3.1.0
[3.0.0]: https://github.com/citygml4j/citygml4j/releases/tag/v3.0.0
[3.0.0-rc.5]: https://github.com/citygml4j/citygml4j/releases/tag/v3.0.0-rc.5
[Before 3.0.0]: https://github.com/citygml4j/citygml4j/blob/citygml4j-v2/CHANGES.md
