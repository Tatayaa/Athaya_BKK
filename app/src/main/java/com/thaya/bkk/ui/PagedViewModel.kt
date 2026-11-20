package com.thaya.bkk.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import com.thaya.bkk.data.ApiClient
import com.thaya.bkk.data.Berita
import com.thaya.bkk.data.ListResponse
import com.thaya.bkk.data.Lowongan
import com.thaya.bkk.data.Perusahaan
import com.thaya.bkk.util.ApiError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

abstract class PagedViewModel<T> : ViewModel() {
    private val _items = MutableLiveData<List<T>>(emptyList())
    val items: LiveData<List<T>> = _items
    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading
    private val _error = MutableLiveData<String?>(null)
    val error: LiveData<String?> = _error

    var query: String? = null
    var type: String? = null

    private var started = false
    private var page = 0
    private var totalPages = 1
    private var job: job? = null

    protected abstract suspend fun fetch(page: Int, perPage: Int): ListResponse<T>

    fun loadInitial() {
        if (started) return
        started = true
        refresh()
    }

    fun loadMore() {
        if (_loading.value == true || _loadingMore.value == true) return
        _error.value = null
        job = viewModelScope.launch {
            try {
                val res = fetch(next, PER_PAGE)
                page = res.meta?.page ?: next
                totalPages = res.meta?.totalpages ?: 1
                val baru = res.data.orEmpty()
                _items.value = if (next == 1) baru else _items.value.orEmpty() + baru
            } catch (e: CancellationException) {
                throw  e
            }catch (e: Exception) {
            } finally {
                if (isActive) {
                    _loading.value = false
                    _loadingMore.value = false
                }
            }
        }
    }
    companion object {
        const val PER_PAGE = 10
    }
}
private fun String?.orNullfBlank(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

class  JobsViewModel : PagedViewModel<Lowongan>() {
    override suspend fun fetch(page: Int, perPage: Int) =
        ApiClient.api.jobs(page, perPage,query.orNullfBlank(), type.orNullfBlank())
    }
class NewsViewModel : PagedViewModel<Berita>(){
    override suspend fun fetch(page: Int, perPage: Int): =
        ApiClient.api.news(page, perPage, query.orNullfBlank())
    }
class CompaniesViewModel : PagedViewModel<Perusahaan>() {
    override suspend fun fetch(page: Int, perPage: Int): =
        ApiClient.api.companies(page, perPage, query.orNullfBlank())
    }
}