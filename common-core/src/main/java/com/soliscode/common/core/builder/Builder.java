/*
 * Copyright 2024 Evan Bergstrom
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.soliscode.common.core.builder;


/// Interface for classes that implement the builder pattern.
///
/// Benefits of using a builder class:
/// - Clarity: Helps manage complex constructors with many parameters, improving code readability.
/// - Flexibility: Allows the user to specify only the required attributes for building an object, while optional
///    parameters can remain with their default values.
/// - Immutability: Once the object is constructed, it can be immutable, ensuring its state doesn't change unexpectedly
///   after creation.
///
/// @implSpec
/// Classes implementing the builder interface must provide two methods;
/// - [build][#build] - The method used to construct objects.
/// - [self][#self] - Method used by superclasses to return a reference to the instantiated builder class.
///
/// The `build` method should either return a valid constructed object, or throw an exception indicating why it cannot
/// do so. The build method should not modify the state of the builder, and the caller should be able to invoke it
/// multiple times to create multiple objects.
///
/// Each modifier method on the builder should return a reference to the builder so that the builder can be constructed
/// using a fluent programming style. Instead of returning `this`, builder classes should use the `self` method to
/// return a reference, which makes it easier to implement a hierarchy of builder classes.
///
/// @param <B>  The builder class.
/// @param <C>  The class of the object produced by the builder.
/// @author evanbergstrom
/// @since 1.0.0
public interface Builder<B, C> {

    /// Returns the builder. This is used to get the builder as an instance of it's most derived class. This is required
    /// so that intermediate builder classes can return the builder from each method and maintain the full
    /// method interface of the most derived class.
    ///
    /// @return An instance of the builder.
    B self();

    /// Build and instance of the object produced by the builder. This function can be called multiple times.
    ///
    /// @implSpec
    /// Implementations of the `build` method must always return a properly constructed object. If the builder id in a
    /// state that does not allow the construction of a valid object, then an `IncompleteBuilderException" or an
    /// `InvalidBuilderException` exception should be thrown. For repeated invocations of the build method, the
    /// following properties must hold:
    /// - Repeatedly calling the build method without calling any other methods should produce multiple identical
    ///   object.
    /// - After calling the `build` method it should be possible to call other methods that change the state of the
    ///   builder and then m,ake subsequent calls to the `build` method that will produce objects that use the new
    ///   builder state.
    ///
    /// @return an instance of the built object.
    /// @throws IncompleteBuilderException if all the required fields have not been set.
    /// @throws InvalidBuilderException if any of the fields are invalid.
    C build();

    /// Return a copy of the builder object with all the same fields values set. This is an optional method.
    ///
    /// @return a copy of the builder.
    /// @throws UnsupportedOperationException if this method is not supported.
    default B copy() {
        throw new UnsupportedOperationException();
    }

    /// Check the values that have been set in to the builder are valid. This method allows the caller to check
    /// the validity of the object before it is built, or skip the validation step when they already know that
    /// the values are correct.
    ///
    /// This method should be called when initializing a builder class such that it should be usable to create objects
    /// and then passing the builder of to another method. This method can be used to check the validity of the builder
    /// and throw an exception at the point of the initialization rather than on first use where those occur in
    /// different locations. This is especially helpful when storing the builder to be used later when the method that
    /// constructed the builder is no longer on the stack.
    ///
    /// @implSpec
    /// The default implementation performs no checks and returns [self][#self]. It does not detect a builder that
    /// [build][#build] would refuse; a builder whose fields can be checked before building should override it.
    ///
    /// @return An instance of the builder.
    /// @throws IncompleteBuilderException if all the required fields have not been set.
    /// @throws InvalidBuilderException if any of the fields are invalid.
    default B validate() {
        return self();
    }
}
