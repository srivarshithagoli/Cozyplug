
import itemBlanketFleece from '../assets/item-blanket-fleece.jpg'
import itemBlankets from '../assets/item-blankets.jpg'
import itemBoots from '../assets/item-boots.jpg'
import itemCoatSingle from '../assets/item-coat-single.jpg'
import itemCoats from '../assets/item-coats.jpg'
import itemHygieneKit from '../assets/item-hygiene-kit.jpg'
import itemSocks from '../assets/item-socks.jpg'
import itemWinterKit from '../assets/item-winter-kit.jpg'
import siteCedarShelter from '../assets/site-cedar-shelter.jpg'
import siteElmYouth from '../assets/site-elm-youth.jpg'
import siteHarborAnnex from '../assets/site-harbor-annex.jpg'
import siteNorthside from '../assets/site-northside.jpg'
import siteOldMill from '../assets/site-old-mill.jpg'
import siteRiverLibrary from '../assets/site-river-library.jpg'
import siteWestfieldTransit from '../assets/site-westfield-transit.jpg'
import type { AllocationItem } from '../types/allocation.ts'
import type { InventoryCategory, InventoryItem } from '../types/inventory.ts'

const categoryImages: Record<InventoryCategory, string> = {
  Coats: itemCoats,
  Blankets: itemBlankets,
  Boots: itemBoots,
  Socks: itemSocks,
  'Winter kits': itemWinterKit,
  'Hygiene kits': itemHygieneKit,
}

const skuCategoryImages: Record<string, string> = {
  BLK: itemBlankets,
  COT: itemCoats,
  BOT: itemBoots,
  SDK: itemSocks,
  KIT: itemWinterKit,
  HYG: itemHygieneKit,
}

const collectionPointImages: Record<string, string> = {
  'cp-north': siteNorthside,
  'cp-river': siteRiverLibrary,
  'cp-elm': siteElmYouth,
  'cp-harbor': siteHarborAnnex,
  'cp-cedar': siteCedarShelter,
  'cp-west': siteWestfieldTransit,
  'cp-old': siteOldMill,
}

export { itemCoats, siteElmYouth }

export function inventoryImage(item: InventoryItem): string {
  const name = item.name.toLowerCase()

  if (name.includes('fleece') || name.includes('mylar')) return itemBlanketFleece
  if (name.includes('overcoat') || name.includes('snowsuit')) return itemCoatSingle

  return categoryImages[item.category]
}

export function allocationImage(allocation: AllocationItem): string {
  const prefix = allocation.sku.split('-')[0]?.toUpperCase() ?? ''
  const mapped = skuCategoryImages[prefix]

  if (mapped) return mapped

  const name = allocation.name?.toLowerCase() ?? ''

  if (name.includes('blanket')) return itemBlankets
  if (name.includes('boot')) return itemBoots
  if (name.includes('sock')) return itemSocks
  if (name.includes('hygiene')) return itemHygieneKit
  if (name.includes('kit')) return itemWinterKit

  return itemCoats
}

export function collectionPointImage(pointId: string): string {
  return collectionPointImages[pointId] ?? siteNorthside
}
