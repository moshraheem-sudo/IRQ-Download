package com.example

import android.app.Application

class IrqBrowserApplication : Application() {
  val container: IrqBrowserContainer by lazy { IrqBrowserContainer(this) }
}
