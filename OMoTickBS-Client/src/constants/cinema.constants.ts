import type { CinemaDocumentType } from '@/types/cinema/cinema.dto'
import type { CinemaDocumentsFormValues } from '@/types/cinema/cinema.form'

export const CINEMA_DOCUMENT_TYPE_TO_FORM_KEY: Record<
  CinemaDocumentType,
  keyof CinemaDocumentsFormValues
> = {
  BRANCH_BUSINESS_CERTIFICATE: 'branchBusinessCertificate',
  FIRE_SAFETY_CERTIFICATE: 'fireSafetyCertificate',
  FOOD_SAFETY_LICENSE: 'foodSafetyLicense',
  PREMISES_LEASE_CONTRACT: 'premisesLeaseContract',
  CINEMA_LOCATION_LICENSE: 'cinemaLocationLicense'
}
