package com.er.forever.feature.map

import android.content.Context
import com.amap.api.maps.MapsInitializer
import com.amap.api.services.core.LatLonPoint
import com.amap.api.services.core.PoiItemV2
import com.amap.api.services.core.ServiceSettings
import com.amap.api.services.geocoder.GeocodeResult
import com.amap.api.services.geocoder.GeocodeSearch
import com.amap.api.services.geocoder.RegeocodeQuery
import com.amap.api.services.geocoder.RegeocodeResult
import com.amap.api.services.poisearch.PoiResultV2
import com.amap.api.services.poisearch.PoiSearchV2
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class PoiCandidate(
    val poiId: String,
    val name: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val adcode: String,
    val cityCode: String,
    val city: String
)

object AmapSearchHelper {

    fun applyPrivacyAgreed(context: Context) {
        val appContext = context.applicationContext
        MapsInitializer.updatePrivacyShow(appContext, true, true)
        MapsInitializer.updatePrivacyAgree(appContext, true)
        ServiceSettings.updatePrivacyShow(appContext, true, true)
        ServiceSettings.updatePrivacyAgree(appContext, true)
    }

    suspend fun searchPoi(
        context: Context,
        keyword: String,
        city: String = ""
    ): List<PoiCandidate> = suspendCancellableCoroutine { cont ->
        applyPrivacyAgreed(context)
        val query = PoiSearchV2.Query(keyword.trim(), "", city).apply {
            pageSize = 20
            pageNum = 1
        }
        val search = PoiSearchV2(context.applicationContext, query)
        search.setOnPoiSearchListener(object : PoiSearchV2.OnPoiSearchListener {
            override fun onPoiSearched(result: PoiResultV2?, rCode: Int) {
                if (!cont.isActive) return
                if (rCode == 1000 && result != null) {
                    val list = result.pois.orEmpty().mapNotNull { item ->
                        val pt = item.latLonPoint ?: return@mapNotNull null
                        PoiCandidate(
                            poiId = item.poiId.orEmpty(),
                            name = item.title.orEmpty(),
                            address = item.snippet.orEmpty(),
                            lat = pt.latitude,
                            lng = pt.longitude,
                            adcode = item.adCode.orEmpty(),
                            cityCode = item.cityCode.orEmpty(),
                            city = item.cityName.orEmpty()
                        )
                    }
                    cont.resume(list)
                } else {
                    cont.resumeWithException(IllegalStateException("高德 POI 搜索失败（错误码 $rCode）"))
                }
            }

            override fun onPoiItemSearched(item: PoiItemV2?, rCode: Int) = Unit
        })
        search.searchPOIAsyn()
    }

    suspend fun reverseGeocode(
        context: Context,
        lat: Double,
        lng: Double
    ): PoiCandidate = suspendCancellableCoroutine { cont ->
        applyPrivacyAgreed(context)
        val search = GeocodeSearch(context.applicationContext)
        search.setOnGeocodeSearchListener(object : GeocodeSearch.OnGeocodeSearchListener {
            override fun onRegeocodeSearched(result: RegeocodeResult?, rCode: Int) {
                if (!cont.isActive) return
                if (rCode == 1000 && result?.regeocodeAddress != null) {
                    val addr = result.regeocodeAddress
                    val cityName = addr.city?.takeIf { it.isNotBlank() } ?: addr.province.orEmpty()
                    val shortName = addr.building?.takeIf { it.isNotBlank() }
                        ?: addr.neighborhood?.takeIf { it.isNotBlank() }
                        ?: addr.streetNumber?.street?.takeIf { it.isNotBlank() }
                        ?: addr.formatAddress?.take(18).orEmpty().ifBlank { "地图选点" }
                    cont.resume(
                        PoiCandidate(
                            poiId = "",
                            name = shortName,
                            address = addr.formatAddress.orEmpty(),
                            lat = lat,
                            lng = lng,
                            adcode = addr.adCode.orEmpty(),
                            cityCode = addr.cityCode.orEmpty(),
                            city = cityName
                        )
                    )
                } else {
                    cont.resume(
                        PoiCandidate(
                            poiId = "",
                            name = "地图选点",
                            address = "%.5f, %.5f".format(lat, lng),
                            lat = lat,
                            lng = lng,
                            adcode = "",
                            cityCode = "",
                            city = ""
                        )
                    )
                }
            }

            override fun onGeocodeSearched(result: GeocodeResult?, rCode: Int) = Unit
        })
        search.getFromLocationAsyn(
            RegeocodeQuery(LatLonPoint(lat, lng), 200f, GeocodeSearch.AMAP)
        )
    }
}
