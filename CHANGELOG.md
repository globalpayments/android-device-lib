
# Change Log
All notable changes to this project will be documented in this file.

## [2.2.4] - 2026-12-10
 
### Added
- New variable added to SafTransaction for approved amount, which is updated upon successful upload.

### Changed

### Fixed


## [2.2.3] - 2026-12-03
 
### Added
- Apigee-based mutual authentication for Puck 1000: Apigee OAuth/certificate services, certificate lifecycle management, bundle validation and Android certificate store.

### Changed
- Updated the Ingenico roamreader SDK to version 2.6.6.1 (previously used 2.6.5.7).

### Fixed
- Fixed issue with SAF follow-up transactions being marked as cancelled instead of declined when initial transaction was declined (AH-3470).


## [2.2.2] - 2026-11-19
 
### Added
- Added setDefaultBeepEnabled(boolean) / isDefaultBeepEnabled() on Puck1000Device to control the card-read beep the SDK plays itself (AH-3389).
- Custom logging support for Puck 1000 devices.
- Support to determine the device firmware environment (Puck 1000).

### Changed
- Updated functionality for SAF DB items after successful upload with response code, response message, and gateway transaction ID (AH-3445).

### Fixed
- Fixed issue with being able to toggle on/off SAF between connections (AH-3444).


## [2.2.1] - 2026-11-05
 
### Added
- Adds firmware metadata, version-comparison utilities, and controller support for discovering and installing bundled firmware (Puck 1000).

### Changed
- TransactionManager will now ignore new transaction requests if one is already in progress (AH-3298).

### Fixed
- Fixed issue with provision updating.
- Fixed issue with follow-up SAF transaction having their target Txn ID incorrectly updated (AH-3340).


## [2.2.0] - 2026-10-28
 
### Added
- Added support for the Puck 1000 (GH27) terminal (Credit Sale, Credit Auth, Credit Incremental Auth, Credit Capture, Credit Adjust, Credit Return, Credit Reversal, Credit Void, Credit Verify, Batch Close, Surcharge and SAF).
- Added support for mutual authentication where puck FW25 and above is required 

### Changed
- Updated `globalpayments-core` and `globalpayments-portico` to 1.1.0.

## [2.1.9] - 2026-10-21
 
### Added

### Changed

### Fixed
- Fixed issue with how 504 Gateway Timeout errors were handled (AH-3102).
- Fixed provision loading after firmware update for Moby 5500.


## [2.1.8] - 2026-10-08
 
### Added

### Changed
- Updated SAF logic to no longer save to storage when transaction was cancelled (AH-3189).
### Fixed
- Fixed a null pointer exception for surcharge when no tax value was provided.
- Fixed logic for follow-up transactions targeting transactions that failed due to non-generic decline (AH-3242).


## [2.1.7] - 2026-10-01
 
### Added

### Changed
- Updated the Ingenico SDK dependencies to version 2.6.5.7 (previously used 2.6.1.7).
### Fixed
- Fixed crash issue caused by NullPointerException when uploading SAF with low/no network (AH-3188).


## [2.1.6] - 2026-09-24
 
### Added

### Changed
- Brought back previous surcharge functionality while retaining the new functionality.
### Fixed
- Fixed issue whitespace at beginning or end of certain portico credentials causing a NumberFormatException and improved error handling for invalid non-number values (AH-3149).
- Added missing item to 2.1.5 changelog for logging control (see below).


## [2.1.5] - 2026-09-17
 
### Added
- Terminal logging control and coverage.
### Changed
- Update surcharge functionality so the SDK no longer calculates the surcharge amount and the application is responsible for calculating the final amounts for total, tax, and surcharge (the example-app shows an example of this) (AH-2551). 
### Fixed
- Fixed issue with cancel transaction (AH-3040).
- Fixed SAF handling for tip adjust on declined transaction (AH-3075).
- Fixed issue with manual disconnect not allowing credential changes for next initialize (AH-3083).


## [2.1.4] - 2026-08-27
 
### Added
- Added setMobyAutoRebootDisabled to ConnectionConfig. Setting this to true will clear the scheduled reboots (Moby devices only).
- Added resetDevice to MobyDevice which reboots the moby device when called.
### Changed
- Updated error handling for SAF upload to keep transactions from incorrectly being removed from pending list.
- Updated handling for SYSTEM ERROR issuer response code so that the transaction is kept in the pending list.
- Updated Ingenico SDK from version 2.6.1.6 to 2.6.1.7.
### Fixed
- Updated USB logic for Moby to prevent reboots from putting the device in a bad state and preventing reconnection.
- Fixed ConcurrentModificationException that could occur when doing a sale immediately after connecting.
- Fixed issue with production toggle not working correctly for TransIT.


## [2.1.2] - 2026-07-23
 
### Added

### Changed

### Fixed
- Updated error handling for invalid transaction ID for SAF transactions so they are not kept in the pending list and the upload process continues.
- Updates for SAF items to prevent trackdata from being empty.


## [2.1.1] - 2026-07-09
 
### Added
- Added cancelSAFUpload function that end the upload process after the current transaction upload completes.
### Changed
- Updated uploadSAF to function separately from other transactions so they can be done at the same time.
- Updated USB discovery to include delay on device search callback.
### Fixed


## [2.1.0] - 2026-06-25
 
### Added
- Added support for the TransIT gateway.
### Changed

### Fixed


## [2.0.6] - 2026-06-18
 
### Added

### Changed
- Attempting to start a transaction while SAF upload is in progress will now return an error.
### Fixed
- Fixed cancel for SAF upload which will allow the current transaction being processed to complete before ending the upload process.


## [2.0.5] - 2026-05-21
 
### Added

### Changed
- Updated Ingenico RUA library from 2.4.11.2 to 2.6.1.6.
- Updated maven group/package to com.globalpayments (previously com.heartlandpaymentsystems).
### Fixed


## [2.0.4] - 2026-04-23
 
### Added
- Additional terminal statuses included for Ingenico Moby 5500.
### Changed
- Updated SAF upload so that no new surcharge is added.
### Fixed


## [2.0.3] - 2026-03-31
 
### Added

### Changed

### Fixed
- Fixed various issues with SAF, specifically SAF upload.


## [2.0.2] - 2026-02-24
 
### Added

### Changed

### Fixed
- Fixed issue with sometimes having a missing KSN for offline transactions.
- Fixed exception/crash for SAF upload.
- Fixed bluetooth issue for Android 12+ devices.


## [2.0.1] - 2025-09-16
 
### Added

### Changed
- Updated project gradle settings.
### Fixed
- Fixed exception occurring when using incorrect card type for gift card read.


## [2.0.0] - 2025-06-24
 
### Added

### Changed
- Updated package names to be 'globalpayments' instead of 'heartlandpaymentsystems'. Updated maven settings for the libraries.
### Fixed



## [1.4.5] - 2025-06-10
 
### Added
- Added option for custom surcharge percentage (between 2% and 3%) to the ConnectionConfig.
### Changed

### Fixed



## [1.4.4] - 2025-01-30
 
### Added

### Changed

### Fixed
- Added pan length check to isFleet() to prevent a StringIndexOutOfBoundsException from occurring.


## [1.4.3] - 2024-11-07
 
### Added
- Added optional tax amount values for Sale and Auth. These values are considered part of the total, the same as gratuity.
- Added pre-tax/post-tax toggle for surcharge inside ConnectionConfig. If pre-tax is enabled, then the tax amount is subtracted from the total before calculating the surcharge amount.
### Changed

### Fixed


## [1.4.2] - 2024-10-24
 
### Added

### Changed
- Updated the onError callback for reader timeout to have the value of "ReaderTimeout" for error.getMessage().
### Fixed
- Fixed intermittent exception caused by a bad PAN value for fleet check.


## [1.4.1] - 2024-10-15
 
### Added

### Changed

### Fixed
- Fixed logic for uploadSAF so that SafListener.onError is called when there is still no connection.


## [1.4.0] - 2024-09-17
 
### Added
- Added surcharge functionality which can be enabled/disabled with ConnectionConfig.setSurchargeEnabled(boolean).
### Changed
- Changed the return value for onCardholderInteractionRequested from void to boolean. You should return true if the interaction was handled and false if it wasn't.
### Fixed


## [1.3.17] - 2024-07-25
 
### Added
- Updated transactions to autofill the UniqueDeviceId header value with the last 4 digits of the connected terminal.
### Changed

### Fixed


## [1.3.16] - 2024-07-02
 
### Added

### Changed
- Updated gradle plugin version to resolve macroscope issues.
### Fixed
- Fixed issue with void and refund transactions caused by previous update for client Txn ID (1.3.14).


## [1.3.15] - 2024-06-25
 
### Added
- Added terminal status indicator to TerminalResponse.
### Changed
- Removed unused code that was giving warnings in macroscope.
### Fixed
- Fixed NullPointerException that occurred when attempting to uploadSAF.


## [1.3.14] - 2024-04-23
 
### Added
- Added support for cardBrandTxnId which is used for multi-use token requests.
### Changed

### Fixed
- Fixed issue with clientTxnId not being included in requests for multiple transaction types.


## [1.3.13] - 2024-03-21
 
### Added
- Added support for requesting a multi-use token to CreditSaleBuilder and also added support for using a multi-use token.
### Changed

### Fixed


## [1.3.12] - 2024-03-07
 
### Added
- Added config/provision over-the-air updating for Moby 5500.
### Changed

### Fixed


## [1.3.11] - 2024-02-22
 
### Added

### Changed

### Fixed
- Fixed issue for C2X/C3X which caused the previous device to connect instead of the newly selected device.

## [1.3.10] - 2024-02-08
 
### Added

### Changed

### Fixed
- Updated bbpos library to resolve connection issue for C3X.
- Fixed issue with onProgress callback for Moby firmware updates.

## [1.3.9] - 2024-01-16
 
### Added
- Store and forward (SAF) support added for C2X, C3X, and Moby 5500 devices.
### Changed

### Fixed
- Fixed issue with bad state caused by cancel call when no transaction is running.

## [1.3.8] - 2024-01-04
 
### Added

### Changed

### Fixed
- Added missing apostrophe for TerminalResponse toString().
- Fixed crash on transaction caused by config parsing changes introduced in 1.3.6.

## [1.3.7] - 2023-12-12
 
### Added
- Over-the-air firmware updates for Moby 5500.
### Changed

### Fixed
- Fixed issue for ACC on mastercard.

## [1.3.6] - 2023-11-02
 
### Added

### Changed
- Updated the Ingenico SDK to the latest version.
### Fixed
- Setup work-around for incorrect KSN by limiting it to the proper length.

## [1.3.5] - 2023-09-28
 
### Added

### Changed
- Made updates to sample app: Adding disconnect button, firmware check, and other UI updates.
- Updated MobyDevice to reset TransactionManager after disconnect.
### Fixed


## [1.3.4] - 2023-09-19
 
### Added

### Changed
- Updated provision loading to allow environment switching at runtime.
- Updated version of global payments java SDK.
### Fixed
- Fixed bug that caused an automatic reconnect when attempting to scan after disconnecting.

## [1.3.3] - 2023-08-29
 
### Added

### Changed
 
### Fixed
- Fixed maven issue with out-of-date dependency library.

## [1.3.1] - 2023-07-18
 
### Added

- C2XDevice now also supports C3X devices.
- Remote Key Injection added for C2X and C3X devices.

### Changed
 
### Fixed
- Fixed issue with OTA config updates performing firmware update instead.
 
## [1.3.0] - 2023-06-15
 
### Added

- Moby 5500 support was added to the SDK. Use the MobyDevice class to interact with Moby 5500 devices.
- The onDisconnected() function was added to the DeviceListener interface.
- Added ErrorType variable to the onError() callbacks for DeviceListener and TransactionListener.

### Changed
 
### Fixed
