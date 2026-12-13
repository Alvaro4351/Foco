package com.pamn.foco.di

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.pamn.foco.FocoApplication

/*
 * Atajos para llegar al AppContainer.
 * Así el ViewModel recibe sus dependencias por el constructor y en los tests
 * se le pueden pasar versiones falsas.
 */

/** El contenedor de la app, dentro de un initializer { } de viewModelFactory. */
val CreationExtras.appContainer: AppContainer
    get() = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FocoApplication).container

/** El contenedor de la app a partir de cualquier Context (por ejemplo, LocalContext.current). */
val Context.appContainer: AppContainer
    get() = (applicationContext as FocoApplication).container
