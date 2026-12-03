package com.thaya.bkk.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thaya.bkk.data.ApiClient
import com.thaya.bkk.data.Berita
import com.thaya.bkk.data.ListResponse
import com.thaya.bkk.data.Lowongan
import com.thaya.bkk.data.Perusahaan
import com.thaya.bkk.util.ApiError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

abstract class PagedViewModel<T> : ViewModel() {
    private val _items = MutableLiveData<List<T>>(emptyList())
    val items: LiveData<List<T>> = _items

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _loadingMore = MutableLiveData(false)
    val loadingMore: LiveData<Boolean> = _loadingMore

    private val _error = MutableLiveData<String?>(null)
    val error: LiveData<String?> = _error

    var query: String? = null
    var type: String? = null

    private var started = false
    private var page = 0
    private var totalPages = 1
    private var job: Job? = null

    protected abstract suspend fun fetch(page: Int, perPage: Int): ListResponse<T>

    fun loadInitial() {
        if (started) return
        started = true
        refresh()
    }

    fun clearError() {
        _error.value = null
    }

    fun refresh(clear: Boolean = false) {
        job?.cancel()
        page = 0
        totalPages = 1
        _loadingMore.value = false
        if (clear) _items.value = emptyList()
        load()
    }

    fun loadMore() {
        if (_loading.value == true || _loadingMore.value == true) return
        if (page >= totalPages) return
        load()
    }

    private fun load() {
        val target = page + 1
        val pertama = target == 1
        _error.value = null
        if (pertama) _loading.value = true else _loadingMore.value = true

        job = viewModelScope.launch {
            try {
                val res = fetch(target, PER_PAGE)
                page = res.meta?.page ?: target
                totalPages = res.meta?.totalpages ?: 1
                val baru = res.data.orEmpty()
                _items.value = if (pertama) baru else _items.value.orEmpty() + baru
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = ApiError.message(e)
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

private fun String?.orNullIfBlank(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

class JobsViewModel : PagedViewModel<Lowongan>() {
    override suspend fun fetch(page: Int, perPage: Int): ListResponse<Lowongan> =
        ApiClient.api.jobs(page, perPage, query.orNullIfBlank(), type.orNullIfBlank())
}

class NewsViewModel : PagedViewModel<Berita>() {
    override suspend fun fetch(page: Int, perPage: Int): ListResponse<Berita> =
        ApiClient.api.news(page, perPage, query.orNullIfBlank())
}

class CompaniesViewModel : PagedViewModel<Perusahaan>() {
    override suspend fun fetch(page: Int, perPage: Int) =
        ApiClient.api.companies(page, perPage, query.orNullIfBlank(), type.orNullIfBlank())
}