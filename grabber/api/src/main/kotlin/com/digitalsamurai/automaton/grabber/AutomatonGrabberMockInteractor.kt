package com.digitalsamurai.automaton.grabber

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberAddMockException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberDeactivateMockException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberDeleteMockException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberUpdateMockException
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMock
import com.digitalsamurai.automaton.grabber.representation.request.AddMock
import com.digitalsamurai.automaton.grabber.representation.request.DeactivateMock
import com.digitalsamurai.automaton.grabber.representation.request.DeleteMock
import com.digitalsamurai.automaton.grabber.representation.request.UpdateMock
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorage
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorageMeta

public class AutomatonGrabberMockInteractor<M : AutomatonGrabberStorageMeta> internal constructor(
    private val storage: AutomatonGrabberStorage<M>,
) {

    /**
     * Adds a mock linked to a concrete API response.
     *
     * @param request data required to create the mock.
     * @param meta metadata required by the storage.
     * @return added mock or a typed addition error.
     */
    @Throws(
        AutomatonGrabberException.ResponseNotFound::class,
        AutomatonGrabberException.InvalidResponse::class,
        AutomatonGrabberAddMockException.DuplicateId::class,
        AutomatonGrabberException.ResponseConcurrentModification::class,
        AutomatonGrabberAddMockException.Storage::class,
    )
    public suspend fun addMock(
        request: AddMock,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException> {
        return storage.addMock(request = request, meta = meta)
    }

    /**
     * Updates an existing mock without changing its identifier or parent response.
     *
     * @param request mock identifiers, expected version and new mutable content.
     * @param meta metadata required by the storage.
     * @return updated mock or a typed validation, concurrency or storage error.
     */
    @Throws(
        AutomatonGrabberException.MockNotFound::class,
        AutomatonGrabberException.ResponseNotFound::class,
        AutomatonGrabberException.InvalidResponse::class,
        AutomatonGrabberException.MockConcurrentModification::class,
        AutomatonGrabberException.ResponseConcurrentModification::class,
        AutomatonGrabberUpdateMockException.Storage::class,
    )
    public suspend fun updateMock(
        request: UpdateMock,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException> {
        return storage.updateMock(request = request, meta = meta)
    }

    /**
     * Deactivates an existing mock by applying the domain deactivation policy.
     *
     * @param request mock identifiers and the version expected by the caller.
     * @param meta metadata required by the storage.
     * @return deactivated mock or a typed lookup, concurrency or storage error.
     */
    @Throws(
        AutomatonGrabberException.ResponseNotFound::class,
        AutomatonGrabberException.MockNotFound::class,
        AutomatonGrabberException.MockConcurrentModification::class,
        AutomatonGrabberDeactivateMockException.Storage::class,
    )
    public suspend fun deactivateMock(
        request: DeactivateMock,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException> {
        // TODO после деактивации надо оповестить все используемые тесты
        return storage.deactivateMock(request = request, meta = meta)
    }

    /**
     * Deletes a mock when no Automaton Creator test depends on it.
     *
     * @param request mock identifiers and the version expected by the caller.
     * @param meta metadata required by the storage.
     * @return deleted mock or a typed dependency, lookup, concurrency or storage error.
     */
    @Throws(
        AutomatonGrabberDeleteMockException.UsedInTests::class,
        AutomatonGrabberException.ResponseNotFound::class,
        AutomatonGrabberException.MockNotFound::class,
        AutomatonGrabberException.MockConcurrentModification::class,
        AutomatonGrabberDeleteMockException.Storage::class,
    )
    public suspend fun deleteMock(
        request: DeleteMock,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException> {
        if (hasCreatorTestDependencies(request.mockId)) {
            return AutomatonGrabberResult.Failure(
                AutomatonGrabberDeleteMockException.UsedInTests(request.mockId),
            )
        }
        return storage.deleteMock(request = request, meta = meta)
    }

    /**
     * Checks whether Automaton Creator has tests that use the mock.
     *
     * @param mockId project-wide mock identifier.
     * @return true when at least one Creator test depends on the mock.
     */
    private fun hasCreatorTestDependencies(mockId: String): Boolean {
        // TODO заменить заглушку на запрос к Automaton Creator для получения тестов, использующих mockId.
        return false
    }
}
