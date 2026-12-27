package com.lucas.player.ui.navigation

import androidx.compose.runtime.*
import com.lucas.player.model.LibraryCategory

/**
 * Destinos de navegação do Player inspirados na arquitetura do Poweramp (build 1034):
 * - Level 0: Now Playing (cmd_nav_to_main)
 * - Level 1: Library Root (cmd_nav_to_lib)
 * - Level 2: Category List (Pastas, Álbuns, Artistas, Gêneros, etc.)
 * - Level 3: Category Drilldown (Faixas de um Álbum, Álbuns de um Artista, etc.)
 * - Telas de utilidade: Equalizador (cmd_nav_to_eq), Busca (cmd_nav_to_search), Fila
 */
sealed class NavScreen {
    object Home : NavScreen()
    object NowPlaying : NavScreen()
    object LibraryRoot : NavScreen()
    data class CategoryList(val category: LibraryCategory) : NavScreen()
    data class Drilldown(
        val category: LibraryCategory,
        val title: String,
        val subtitle: String = ""
    ) : NavScreen()
    data class ArtistProfile(val artistName: String) : NavScreen()
    data class ArtistTracks(val artistName: String) : NavScreen()
    data class ArtistDiscography(val artistName: String) : NavScreen()
    data class AlbumCollectionDetail(val collectionId: Long) : NavScreen()
    object Equalizer : NavScreen()
    object Search : NavScreen()
    object Queue : NavScreen()
    object MostPlayed : NavScreen()
    object Settings : NavScreen()
}

/**
 * Controlador de navegação com pilha de histórico (backstack) no padrão Apple Music 7.0.2:
 * 4 abas principais: Início, Biblioteca, Fila, Buscar.
 */
class PlayerNavController(initialScreen: NavScreen = NavScreen.Home) {
    private val backStack = mutableStateListOf<NavScreen>(initialScreen)

    val currentScreen: NavScreen
        get() = backStack.lastOrNull() ?: NavScreen.Home

    val isNowPlayingOpen: Boolean
        get() = currentScreen is NavScreen.NowPlaying

    /**
     * Tela subjacente ativa (Home, Biblioteca, Busca, Drilldown, etc.) mantida viva
     * por trás do Player expandido para transição contínua 0f..1f.
     */
    val underlyingScreen: NavScreen
        get() = backStack.lastOrNull { it !is NavScreen.NowPlaying } ?: NavScreen.Home

    val canNavigateUp: Boolean
        get() = backStack.size > 1

    /**
     * Navega para uma nova tela, empilhando no histórico.
     * Evita duplicar a mesma tela no topo.
     */
    fun navigateTo(screen: NavScreen) {
        if (backStack.lastOrNull() != screen) {
            backStack.add(screen)
        }
    }

    /**
     * Substitui a tela do topo da pilha de navegação.
     */
    fun replaceCurrent(screen: NavScreen) {
        if (backStack.isNotEmpty()) {
            backStack[backStack.size - 1] = screen
        } else {
            backStack.add(screen)
        }
    }

    /**
     * Volta um nível na hierarquia de navegação.
     * @return true se desempilhou, false se estava na raiz.
     */
    fun navigateUp(): Boolean {
        return if (backStack.size > 1) {
            backStack.removeAt(backStack.size - 1)
            true
        } else {
            false
        }
    }

    /**
     * Comportamento da aba "Início" na barra inferior:
     */
    fun toggleHome() {
        if (currentScreen is NavScreen.Home) {
            // Já está no início
        } else {
            navigateTo(NavScreen.Home)
        }
    }

    /**
     * Comportamento da aba "Biblioteca" na barra inferior:
     */
    fun toggleLibrary() {
        when (val curr = currentScreen) {
            is NavScreen.ArtistProfile,
            is NavScreen.ArtistTracks,
            is NavScreen.ArtistDiscography,
            is NavScreen.AlbumCollectionDetail,
            is NavScreen.MostPlayed -> {
                navigateTo(NavScreen.LibraryRoot)
            }
            is NavScreen.Drilldown -> {
                navigateTo(NavScreen.CategoryList(curr.category))
            }
            is NavScreen.CategoryList -> {
                navigateTo(NavScreen.LibraryRoot)
            }
            is NavScreen.LibraryRoot -> {
                // Já está na raiz da biblioteca
            }
            else -> {
                navigateTo(NavScreen.LibraryRoot)
            }
        }
    }

    /**
     * Comportamento da aba "Buscar" na barra inferior:
     */
    fun toggleSearch() {
        if (currentScreen is NavScreen.Search) {
            navigateUp()
        } else {
            navigateTo(NavScreen.Search)
        }
    }

    /**
     * Abre a tela do NowPlaying ao tocar em uma faixa ou no MiniPlayer.
     */
    fun openNowPlaying() {
        navigateTo(NavScreen.NowPlaying)
    }

    /**
     * Fecha o NowPlaying se ele estiver no topo da pilha.
     */
    fun closeNowPlaying() {
        if (backStack.lastOrNull() is NavScreen.NowPlaying) {
            if (backStack.size > 1) {
                backStack.removeAt(backStack.size - 1)
            } else {
                backStack[0] = NavScreen.Home
            }
        }
    }

    /**
     * Fecha o NowPlaying (removendo-o do topo) e navega para um destino (ex: Álbum ou Artista).
     */
    fun navigateFromNowPlaying(destination: NavScreen) {
        if (backStack.lastOrNull() is NavScreen.NowPlaying && backStack.size > 1) {
            backStack.removeAt(backStack.size - 1)
        }
        navigateTo(destination)
    }

    /**
     * Reseta a navegação diretamente para a Raiz da Biblioteca.
     */
    fun resetToLibraryRoot() {
        backStack.clear()
        backStack.add(NavScreen.LibraryRoot)
    }
}
